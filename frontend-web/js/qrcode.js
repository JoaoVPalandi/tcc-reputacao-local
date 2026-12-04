/**
 * Gerador leve de QR Code 100% offline (ISO/IEC 18004, modo Byte, ECC nível M).
 * Não depende de nenhuma biblioteca ou CDN externa.
 * Expõe `gerarQrCodeSvg(texto, opcoes)` e `gerarMatrizQrCode(texto)`.
 */
(function (globalScope) {
  "use strict";

  // Tabelas GF(256) com polinômio primitivo 0x11D
  const EXP = new Array(512);
  const LOG = new Array(256);
  (function inicializarGf256() {
    let x = 1;
    for (let i = 0; i < 255; i += 1) {
      EXP[i] = x;
      LOG[x] = i;
      x <<= 1;
      if (x & 0x100) x ^= 0x11d;
    }
    for (let i = 255; i < 512; i += 1) {
      EXP[i] = EXP[i - 255];
    }
  })();

  function gfMul(a, b) {
    if (a === 0 || b === 0) return 0;
    return EXP[LOG[a] + LOG[b]];
  }

  function rsGeneratorPoly(degree) {
    let poly = [1];
    for (let i = 0; i < degree; i += 1) {
      const next = new Array(poly.length + 1).fill(0);
      const factor = EXP[i];
      for (let j = 0; j < poly.length; j += 1) {
        next[j] ^= poly[j];
        next[j + 1] ^= gfMul(poly[j], factor);
      }
      poly = next;
    }
    return poly;
  }

  function rsEncode(data, ecCount) {
    const gen = rsGeneratorPoly(ecCount);
    const res = new Array(data.length + ecCount).fill(0);
    for (let i = 0; i < data.length; i += 1) res[i] = data[i];
    for (let i = 0; i < data.length; i += 1) {
      const coef = res[i];
      if (coef !== 0) {
        for (let j = 0; j < gen.length; j += 1) {
          res[i + j] ^= gfMul(gen[j], coef);
        }
      }
    }
    return res.slice(data.length);
  }

  // Especificações ECC Nível M para versões 1 a 10:
  // [versao, totalCodewords, ecPorBloco, [[numBlocos, dataCodewords], ...], alinhamentos]
  const VERSOES_M = [
    null,
    [1, 26, 10, [[1, 16]], []],
    [2, 44, 16, [[1, 28]], [6, 18]],
    [3, 70, 26, [[1, 44]], [6, 22]],
    [4, 100, 18, [[2, 32]], [6, 26]],
    [5, 134, 24, [[2, 43]], [6, 30]],
    [6, 172, 16, [[4, 27]], [6, 34]],
    [7, 196, 18, [[4, 31]], [6, 22, 38]],
    [8, 242, 22, [[2, 38], [2, 39]], [6, 24, 42]],
    [9, 292, 22, [[3, 36], [2, 37]], [6, 26, 46]],
    [10, 346, 26, [[4, 43], [1, 44]], [6, 28, 50]],
  ];

  // Format info pré-calculada para ECC M (00) + máscara 0..7 com BCH(15,5) e XOR 0x5412
  const FORMAT_INFO_M = [
    0x5412, 0x5125, 0x5e7c, 0x5b4b, 0x45f9, 0x40ce, 0x4f97, 0x4aa0,
  ];

  // Version info pré-calculada para versões 7..10 (18 bits BCH)
  const VERSION_INFO = {
    7: 0x07c94,
    8: 0x085bc,
    9: 0x09a99,
    10: 0x0a4d3,
  };

  function textoParaBytesUtf8(texto) {
    if (typeof TextEncoder !== "undefined") {
      return Array.from(new TextEncoder().encode(texto));
    }
    const bytes = [];
    for (let i = 0; i < texto.length; i += 1) {
      const code = texto.charCodeAt(i);
      if (code < 0x80) bytes.push(code);
      else if (code < 0x800) {
        bytes.push(0xc0 | (code >> 6), 0x80 | (code & 0x3f));
      } else {
        bytes.push(
          0xe0 | (code >> 12),
          0x80 | ((code >> 6) & 0x3f),
          0x80 | (code & 0x3f)
        );
      }
    }
    return bytes;
  }

  function escolherVersao(numBytes) {
    for (let v = 1; v < VERSOES_M.length; v += 1) {
      const [, , , grupos] = VERSOES_M[v];
      const capacidadeData = grupos.reduce((acc, [n, d]) => acc + n * d, 0);
      const cabecalhoBits = 4 + (v <= 9 ? 8 : 16);
      const capacidadeBits = capacidadeData * 8;
      if (cabecalhoBits + numBytes * 8 <= capacidadeBits) {
        return VERSOES_M[v];
      }
    }
    throw new Error("URL muito longa para o gerador QR offline (máx. ~213 bytes).");
  }

  function construirCodewords(bytes, spec) {
    const [versao, , ecPorBloco, grupos] = spec;
    const capacidadeData = grupos.reduce((acc, [n, d]) => acc + n * d, 0);

    const bits = [];
    const pushBits = (val, len) => {
      for (let i = len - 1; i >= 0; i -= 1) {
        bits.push((val >> i) & 1);
      }
    };

    // Modo Byte = 0100
    pushBits(0x4, 4);
    pushBits(bytes.length, versao <= 9 ? 8 : 16);
    for (let i = 0; i < bytes.length; i += 1) {
      pushBits(bytes[i], 8);
    }

    const totalBits = capacidadeData * 8;
    const terminator = Math.min(4, totalBits - bits.length);
    pushBits(0, terminator);
    while (bits.length % 8 !== 0) bits.push(0);

    const dataCodewords = [];
    for (let i = 0; i < bits.length; i += 8) {
      let byte = 0;
      for (let b = 0; b < 8; b += 1) {
        byte = (byte << 1) | bits[i + b];
      }
      dataCodewords.push(byte);
    }

    const padBytes = [0xec, 0x11];
    let padIdx = 0;
    while (dataCodewords.length < capacidadeData) {
      dataCodewords.push(padBytes[padIdx % 2]);
      padIdx += 1;
    }

    // Divide em blocos e calcula ECC
    const blocosData = [];
    const blocosEc = [];
    let offset = 0;
    for (let g = 0; g < grupos.length; g += 1) {
      const [numBlocos, tamBloco] = grupos[g];
      for (let b = 0; b < numBlocos; b += 1) {
        const bloco = dataCodewords.slice(offset, offset + tamBloco);
        offset += tamBloco;
        blocosData.push(bloco);
        blocosEc.push(rsEncode(bloco, ecPorBloco));
      }
    }

    // Intercala data e depois ECC
    const resultado = [];
    const maxDataLen = Math.max(...blocosData.map((b) => b.length));
    for (let i = 0; i < maxDataLen; i += 1) {
      for (let b = 0; b < blocosData.length; b += 1) {
        if (i < blocosData[b].length) resultado.push(blocosData[b][i]);
      }
    }
    for (let i = 0; i < ecPorBloco; i += 1) {
      for (let b = 0; b < blocosEc.length; b += 1) {
        resultado.push(blocosEc[b][i]);
      }
    }
    return resultado;
  }

  function criarMatrizVazia(tamanho) {
    return Array.from({ length: tamanho }, () => new Array(tamanho).fill(null));
  }

  function colocarFinder(matriz, reservado, row, col) {
    const tamanho = matriz.length;
    for (let r = -1; r <= 7; r += 1) {
      for (let c = -1; c <= 7; c += 1) {
        const rr = row + r;
        const cc = col + c;
        if (rr < 0 || rr >= tamanho || cc < 0 || cc >= tamanho) continue;
        const escuro =
          r >= 0 &&
          r <= 6 &&
          c >= 0 &&
          c <= 6 &&
          (r === 0 || r === 6 || c === 0 || c === 6 || (r >= 2 && r <= 4 && c >= 2 && c <= 4));
        matriz[rr][cc] = escuro ? 1 : 0;
        reservado[rr][cc] = true;
      }
    }
  }

  function colocarAlinhamento(matriz, reservado, centerR, centerC) {
    for (let r = -2; r <= 2; r += 1) {
      for (let c = -2; c <= 2; c += 1) {
        const escuro = Math.abs(r) === 2 || Math.abs(c) === 2 || (r === 0 && c === 0);
        matriz[centerR + r][centerC + c] = escuro ? 1 : 0;
        reservado[centerR + r][centerC + c] = true;
      }
    }
  }

  function inicializarPadroes(spec) {
    const [versao, , , , alinhamentos] = spec;
    const tamanho = versao * 4 + 17;
    const matriz = criarMatrizVazia(tamanho);
    const reservado = Array.from({ length: tamanho }, () => new Array(tamanho).fill(false));

    colocarFinder(matriz, reservado, 0, 0);
    colocarFinder(matriz, reservado, 0, tamanho - 7);
    colocarFinder(matriz, reservado, tamanho - 7, 0);

    // Timing patterns
    for (let i = 8; i < tamanho - 8; i += 1) {
      const bit = i % 2 === 0 ? 1 : 0;
      if (!reservado[6][i]) {
        matriz[6][i] = bit;
        reservado[6][i] = true;
      }
      if (!reservado[i][6]) {
        matriz[i][6] = bit;
        reservado[i][6] = true;
      }
    }

    // Dark module
    matriz[4 * versao + 9][8] = 1;
    reservado[4 * versao + 9][8] = true;

    // Alignment patterns
    if (alinhamentos.length >= 2) {
      for (let i = 0; i < alinhamentos.length; i += 1) {
        for (let j = 0; j < alinhamentos.length; j += 1) {
          const r = alinhamentos[i];
          const c = alinhamentos[j];
          const sobreFinder =
            (r <= 8 && c <= 8) ||
            (r <= 8 && c >= tamanho - 8) ||
            (r >= tamanho - 8 && c <= 8);
          if (!sobreFinder) {
            colocarAlinhamento(matriz, reservado, r, c);
          }
        }
      }
    }

    // Reserva áreas de Format Info
    for (let i = 0; i < 9; i += 1) {
      if (i !== 6) {
        reservado[8][i] = true;
        reservado[i][8] = true;
      }
    }
    for (let i = 0; i < 8; i += 1) {
      reservado[8][tamanho - 1 - i] = true;
      if (i < 7) reservado[tamanho - 1 - i][8] = true;
    }

    // Version info para v >= 7
    if (versao >= 7 && VERSION_INFO[versao]) {
      const info = VERSION_INFO[versao];
      for (let i = 0; i < 18; i += 1) {
        const bit = (info >> i) & 1;
        const a = Math.floor(i / 3);
        const b = (i % 3) + tamanho - 11;
        matriz[a][b] = bit;
        reservado[a][b] = true;
        matriz[b][a] = bit;
        reservado[b][a] = true;
      }
    }

    return { matriz, reservado, tamanho };
  }

  function preencherDados(matriz, reservado, codewords) {
    const tamanho = matriz.length;
    const totalBits = codewords.length * 8;
    let bitIdx = 0;
    let subir = true;

    for (let col = tamanho - 1; col >= 1; col -= 2) {
      if (col === 6) col -= 1;
      for (let step = 0; step < tamanho; step += 1) {
        const row = subir ? tamanho - 1 - step : step;
        for (let dx = 0; dx < 2; dx += 1) {
          const c = col - dx;
          if (!reservado[row][c]) {
            let bit = 0;
            if (bitIdx < totalBits) {
              const byte = codewords[bitIdx >> 3];
              bit = (byte >> (7 - (bitIdx & 7))) & 1;
              bitIdx += 1;
            }
            matriz[row][c] = bit;
          }
        }
      }
      subir = !subir;
    }
  }

  function aplicarMascaraEFormato(baseMatriz, reservado, maskId, tamanho) {
    const m = baseMatriz.map((row) => row.slice());
    const condicao = (r, c) => {
      switch (maskId) {
        case 0: return (r + c) % 2 === 0;
        case 1: return r % 2 === 0;
        case 2: return c % 3 === 0;
        case 3: return (r + c) % 3 === 0;
        case 4: return (Math.floor(r / 2) + Math.floor(c / 3)) % 2 === 0;
        case 5: return ((r * c) % 2) + ((r * c) % 3) === 0;
        case 6: return (((r * c) % 2) + ((r * c) % 3)) % 2 === 0;
        case 7: return (((r + c) % 2) + ((r * c) % 3)) % 2 === 0;
        default: return false;
      }
    };

    for (let r = 0; r < tamanho; r += 1) {
      for (let c = 0; c < tamanho; c += 1) {
        if (!reservado[r][c] && condicao(r, c)) {
          m[r][c] ^= 1;
        }
      }
    }

    const fmt = FORMAT_INFO_M[maskId];
    for (let i = 0; i < 15; i += 1) {
      const bit = (fmt >> i) & 1;
      // Vertical
      if (i < 6) m[i][8] = bit;
      else if (i < 8) m[i + 1][8] = bit;
      else m[tamanho - 15 + i][8] = bit;
      // Horizontal
      if (i < 8) m[8][tamanho - 1 - i] = bit;
      else if (i < 9) m[8][15 - i] = bit;
      else m[8][14 - i] = bit;
    }

    return m;
  }

  function calcularPenalidade(m) {
    const n = m.length;
    let penalty = 0;

    // Regra 1: sequências >= 5 iguais
    for (let r = 0; r < n; r += 1) {
      let runLen = 1;
      for (let c = 1; c < n; c += 1) {
        if (m[r][c] === m[r][c - 1]) {
          runLen += 1;
        } else {
          if (runLen >= 5) penalty += 3 + (runLen - 5);
          runLen = 1;
        }
      }
      if (runLen >= 5) penalty += 3 + (runLen - 5);
    }

    for (let c = 0; c < n; c += 1) {
      let runLen = 1;
      for (let r = 1; r < n; r += 1) {
        if (m[r][c] === m[r - 1][c]) {
          runLen += 1;
        } else {
          if (runLen >= 5) penalty += 3 + (runLen - 5);
          runLen = 1;
        }
      }
      if (runLen >= 5) penalty += 3 + (runLen - 5);
    }

    // Regra 2: blocos 2x2
    for (let r = 0; r < n - 1; r += 1) {
      for (let c = 0; c < n - 1; c += 1) {
        const v = m[r][c];
        if (v === m[r][c + 1] && v === m[r + 1][c] && v === m[r + 1][c + 1]) {
          penalty += 3;
        }
      }
    }

    // Regra 4: balanço de módulos escuros
    let escuros = 0;
    for (let r = 0; r < n; r += 1) {
      for (let c = 0; c < n; c += 1) {
        if (m[r][c] === 1) escuros += 1;
      }
    }
    const pct = (escuros * 100) / (n * n);
    penalty += Math.floor(Math.abs(pct - 50) / 5) * 10;

    return penalty;
  }

  function gerarMatrizQrCode(texto) {
    const bytes = textoParaBytesUtf8(String(texto || ""));
    const spec = escolherVersao(bytes.length);
    const codewords = construirCodewords(bytes, spec);
    const { matriz, reservado, tamanho } = inicializarPadroes(spec);
    preencherDados(matriz, reservado, codewords);

    let melhorMatriz = null;
    let menorPenalidade = Infinity;
    for (let maskId = 0; maskId < 8; maskId += 1) {
      const candidata = aplicarMascaraEFormato(matriz, reservado, maskId, tamanho);
      const pen = calcularPenalidade(candidata);
      if (pen < menorPenalidade) {
        menorPenalidade = pen;
        melhorMatriz = candidata;
      }
    }

    return melhorMatriz;
  }

  function gerarQrCodeSvg(texto, opcoes = {}) {
    const tamanhoPx = opcoes.tamanho || 240;
    const margem = opcoes.margem ?? 3;
    const corEscura = opcoes.corEscura || "#0F172A";
    const corFundo = opcoes.corFundo || "#FFFFFF";

    const matriz = gerarMatrizQrCode(texto);
    const modulos = matriz.length;
    const viewBoxTam = modulos + margem * 2;

    const caminhos = [];
    for (let r = 0; r < modulos; r += 1) {
      for (let c = 0; c < modulos; c += 1) {
        if (matriz[r][c] === 1) {
          caminhos.push(`M${c + margem},${r + margem}h1v1h-1z`);
        }
      }
    }

    return (
      `<svg xmlns="http://www.w3.org/2000/svg" width="${tamanhoPx}" height="${tamanhoPx}" ` +
      `viewBox="0 0 ${viewBoxTam} ${viewBoxTam}" shape-rendering="crispEdges" role="img" aria-label="QR Code da campanha">` +
      `<rect width="${viewBoxTam}" height="${viewBoxTam}" fill="${corFundo}"/>` +
      `<path d="${caminhos.join("")}" fill="${corEscura}"/>` +
      `</svg>`
    );
  }

  globalScope.gerarMatrizQrCode = gerarMatrizQrCode;
  globalScope.gerarQrCodeSvg = gerarQrCodeSvg;
})(typeof window !== "undefined" ? window : globalThis);
