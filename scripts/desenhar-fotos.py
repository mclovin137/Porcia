#!/usr/bin/env python3
"""Desenha as ilustrações dos produtos em loja/fotos. Precisa de cairosvg e Pillow; as imagens prontas ficam no repositório."""
import io
import pathlib

import cairosvg
from PIL import Image

DESTINO = pathlib.Path(__file__).resolve().parent.parent / "loja" / "fotos"
LADO = 480


def rotulo(x, y, w, h, cor, detalhe):
    """Rótulo com uma faixa e um motivo simples, sem texto."""
    return (f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="6" fill="#fffaf0"/>'
            f'<rect x="{x}" y="{y + h - 16}" width="{w}" height="16" fill="{cor}"/>'
            f'<circle cx="{x + w / 2}" cy="{y + h / 2 - 8}" r="{min(w, h) / 4}" fill="{detalhe}"/>')


def pote(cor, tampa, detalhe):
    return (f'<rect x="150" y="150" width="180" height="230" rx="28" fill="{cor}"/>'
            '<rect x="166" y="166" width="14" height="190" rx="7" fill="#ffffff" opacity=".35"/>'
            f'<rect x="142" y="112" width="196" height="46" rx="10" fill="{tampa}"/>'
            f'<rect x="142" y="140" width="196" height="6" fill="#000000" opacity=".18"/>' + rotulo(150, 210, 180, 110, tampa, detalhe))


def pacote(cor, detalhe):
    return (f'<path d="M150 130 L330 130 L342 380 Q240 396 138 380 Z" fill="{cor}"/>'
            f'<path d="M150 130 L330 130 L326 98 L154 98 Z" fill="{cor}"/><path d="M150 130 L330 130 L326 98 L154 98 Z" fill="#000000" opacity=".16"/>'
            '<path d="M330 130 L342 380 Q318 386 304 386 L300 130 Z" fill="#000000" opacity=".10"/>' + rotulo(174, 196, 126, 120, "#5b4632", detalhe))


def lata(cor, detalhe):
    return (f'<rect x="152" y="140" width="176" height="240" fill="{cor}"/><ellipse cx="240" cy="380" rx="88" ry="16" fill="{cor}"/>'
            f'<ellipse cx="240" cy="140" rx="88" ry="16" fill="#e2d0a8"/><rect x="152" y="104" width="176" height="36" fill="#e2d0a8"/>'
            '<ellipse cx="240" cy="104" rx="88" ry="16" fill="#f4e6c6"/><rect x="288" y="140" width="40" height="246" fill="#000000" opacity=".10"/>'
            + rotulo(172, 200, 116, 120, "#5b4632", detalhe))


def barra(cor, escuro):
    return (f'<path d="M110 250 L300 250 L370 190 L180 190 Z" fill="{cor}"/><path d="M110 250 L300 250 L300 350 L110 350 Z" fill="{cor}"/>'
            '<path d="M110 250 L300 250 L300 350 L110 350 Z" fill="#000000" opacity=".12"/>'
            f'<path d="M300 250 L370 190 L370 290 L300 350 Z" fill="{escuro}"/>'
            '<path d="M170 250 L170 350 L215 350 L215 250 L285 190 L240 190 Z" fill="#fffaf0"/>')


PRODUTOS = {
    "acucar": ("#efd9b4", pacote("#b98a52", "#8f5014")), "cafe": ("#e4cfb2", pacote("#4a2f1d", "#4a2f1d")),
    "mel": ("#f7e2ad", pote("#d9921e", "#5b4632", "#e8b84a")), "baru": ("#e7d6bb", pacote("#8a6d45", "#a5683a")),
    "goiabada": ("#f3d3cb", barra("#a8301c", "#7c1f12")), "doce": ("#f1dcc0", pote("#a8662c", "#fbf0d9", "#a8662c")),
    "geleia": ("#e6d3e0", pote("#4b1f3f", "#C8792C", "#4b1f3f")), "farinha": ("#efe6cf", pacote("#e0c37c", "#d2a94e")),
    "polvilho": ("#dfe6dc", pacote("#f7f3e8", "#899d73")), "pimenta": ("#dfe8c9", pote("#c9b13a", "#51633f", "#d35d2b")),
    "cha": ("#dce8d3", lata("#51633f", "#899d73")), "rapadura": ("#ead9c0", barra("#8f5a2a", "#6b3f1a")),
}


def main():
    DESTINO.mkdir(parents=True, exist_ok=True)
    for nome, (fundo, desenho) in PRODUTOS.items():
        svg = (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 480 480"><rect width="480" height="480" fill="{fundo}"/>'
               f'<ellipse cx="240" cy="392" rx="140" ry="18" fill="#000000" opacity=".12"/>{desenho}</svg>')
        png = cairosvg.svg2png(bytestring=svg.encode(), output_width=LADO, output_height=LADO)
        Image.open(io.BytesIO(png)).convert("RGB").save(DESTINO / f"{nome}.webp", quality=84, method=6)


if __name__ == "__main__":
    main()
