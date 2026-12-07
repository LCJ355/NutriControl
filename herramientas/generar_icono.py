# herramientas/generar_icono.py
# Genera los PNG del icono de NutriControl para las densidades clasicas.
#
# Por que hacen falta: el icono adaptativo (mipmap-anydpi-v26) solo lo entienden
# Android 8.0 (API 26) o superior. La aplicacion admite desde API 23, asi que los
# dispositivos antiguos necesitan un PNG normal en las carpetas mipmap-*dpi.
#
# Se dibuja a 4x y se reduce con LANCZOS: así los bordes salen suavizados sin
# depender de bibliotecas de dibujo vectorial.
#
# Uso:  python herramientas/generar_icono.py

from __future__ import annotations

import os
from PIL import Image, ImageDraw

# Lienzo de referencia: las mismas coordenadas que el vectorial de Android.
LIENZO = 108.0
SUPER = 4  # factor de sobremuestreo

# Densidades de Android: carpeta -> lado en px del icono de lanzador.
DENSIDADES = {
    "mdpi": 48,
    "hdpi": 72,
    "xhdpi": 96,
    "xxhdpi": 144,
    "xxxhdpi": 192,
}

# Paleta, alineada con el icono vectorial.
FONDO_ARRIBA = (253, 246, 241)
FONDO_ABAJO = (246, 217, 212)
CUERPO = (192, 24, 43)
PULPA = (242, 195, 200)
ARILO = (216, 35, 60)
BRILLO = (255, 255, 255)
CALIZ = (176, 21, 39)

DIR_RES = os.path.join(
    os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
    "app", "src", "main", "res",
)


def _e(v: float) -> float:
    """Escala una coordenada del lienzo de 108 al tama\u00f1o de dibujo."""
    return v / LIENZO


def dibujar_icono(lado: int, redondo: bool = False) -> Image.Image:
    """Dibuja el icono completo (fondo + granada) a [lado] px."""
    n = lado * SUPER
    img = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    dib = ImageDraw.Draw(img)

    def p(v: float) -> float:
        return _e(v) * n

    # ── Fondo: degradado vertical claro, con esquinas redondeadas ────────────
    fondo = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    grad = Image.new("RGBA", (1, n))
    for y in range(n):
        t = y / max(1, n - 1)
        grad.putpixel((0, y), (
            round(FONDO_ARRIBA[0] + (FONDO_ABAJO[0] - FONDO_ARRIBA[0]) * t),
            round(FONDO_ARRIBA[1] + (FONDO_ABAJO[1] - FONDO_ARRIBA[1]) * t),
            round(FONDO_ARRIBA[2] + (FONDO_ABAJO[2] - FONDO_ARRIBA[2]) * t),
            255,
        ))
    fondo = grad.resize((n, n))

    mascara = Image.new("L", (n, n), 0)
    forma = ImageDraw.Draw(mascara)
    if redondo:
        forma.ellipse([0, 0, n - 1, n - 1], fill=255)
    else:
        forma.rounded_rectangle([0, 0, n - 1, n - 1], radius=n * 0.22, fill=255)
    img.paste(fondo, (0, 0), mascara)
    dib = ImageDraw.Draw(img)

    # ── Caliz (la corona). Se dibuja antes que la fruta para que su base quede
    #    oculta bajo el cuerpo y no parezca flotar por encima. ────────────────
    dib.polygon(
        [
            (p(45), p(40)), (p(44), p(23)), (p(48.5), p(28)), (p(48.5), p(24)),
            (p(54), p(17)), (p(59.5), p(24)), (p(59.5), p(28)), (p(64), p(23)),
            (p(63), p(40)),
        ],
        fill=CALIZ,
    )

    # ── Cuerpo de la granada ─────────────────────────────────────────────────
    dib.ellipse([p(30), p(32), p(78), p(80)], fill=CUERPO)

    # ── Corte frontal: la pulpa blanca que envuelve los arilos ───────────────
    dib.ellipse([p(37), p(42), p(71), p(76)], fill=PULPA)

    # ── Arilos: las semillas, agrupadas de forma irregular como en la fruta ──
    semillas = [
        (47.5, 55.0, 5.2, True),
        (61.5, 54.0, 5.2, True),
        (53.5, 68.0, 5.2, True),
        (43.0, 68.0, 3.6, False),
        (65.5, 68.0, 3.6, False),
    ]
    for cx, cy, radio, con_brillo in semillas:
        dib.ellipse(
            [p(cx - radio), p(cy - radio), p(cx + radio), p(cy + radio)],
            fill=ARILO,
        )
        if con_brillo:
            r2 = 1.9
            capa = Image.new("RGBA", (n, n), (0, 0, 0, 0))
            ImageDraw.Draw(capa).ellipse(
                [
                    p(cx - 1.7 - r2), p(cy - 2.0 - r2),
                    p(cx - 1.7 + r2), p(cy - 2.0 + r2),
                ],
                fill=BRILLO + (128,),
            )
            img = Image.alpha_composite(img, capa)
            dib = ImageDraw.Draw(img)

    return img.resize((lado, lado), Image.LANCZOS)


def main() -> int:
    generados = 0
    for densidad, lado in DENSIDADES.items():
        carpeta = os.path.join(DIR_RES, f"mipmap-{densidad}")
        os.makedirs(carpeta, exist_ok=True)
        dibujar_icono(lado).save(
            os.path.join(carpeta, "ic_launcher.png"), "PNG", optimize=True
        )
        dibujar_icono(lado, redondo=True).save(
            os.path.join(carpeta, "ic_launcher_round.png"), "PNG", optimize=True
        )
        generados += 2
        print(f"  mipmap-{densidad}: {lado}x{lado} px")
    print(f"\n{generados} archivos generados en {DIR_RES}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
