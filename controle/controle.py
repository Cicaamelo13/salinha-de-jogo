# Salinha de jogo - controle virtual (etapa 2)
# Roda no notebook onde o PS5 aparece (chiaki-ng ou PS Remote Play).
# Recebe as teclas e o mouse de quem joga pela Salinha e aperta os botoes
# de um controle de PS4 virtual, que o Remote Play enxerga como um controle de verdade.
# Quais teclas apertam cada botao e configurado na propria Salinha.

import asyncio
import json
import re
import sys
import time

# ---------------- ajustes ----------------
PORTA = 8765
SENSIBILIDADE_MOUSE = 1 / 22   # maior = camera mais rapida
INVERTER_MOUSE_Y = False       # True se a camera subir quando ele puxa o mouse pra baixo
# -----------------------------------------

try:
    import vgamepad as vg
    from websockets.asyncio.server import serve
except ImportError:
    print("Faltam pecas. Rode o arquivo 'Iniciar controle.bat' em vez deste.")
    input("Aperte Enter para fechar...")
    sys.exit(1)

B = vg.DS4_BUTTONS
S = vg.DS4_SPECIAL_BUTTONS
D = vg.DS4_DPAD_DIRECTIONS

# A Salinha ja manda quais botoes do controle estao apertados
# (as teclas sao configuradas la, em "Configurar teclas").

BOTOES = {
    "CROSS": B.DS4_BUTTON_CROSS, "CIRCLE": B.DS4_BUTTON_CIRCLE,
    "SQUARE": B.DS4_BUTTON_SQUARE, "TRIANGLE": B.DS4_BUTTON_TRIANGLE,
    "L1": B.DS4_BUTTON_SHOULDER_LEFT, "R1": B.DS4_BUTTON_SHOULDER_RIGHT,
    "L3": B.DS4_BUTTON_THUMB_LEFT, "R3": B.DS4_BUTTON_THUMB_RIGHT,
    "OPTIONS": B.DS4_BUTTON_OPTIONS, "CREATE": B.DS4_BUTTON_SHARE,
}
ESPECIAIS = {"PS": S.DS4_SPECIAL_BUTTON_PS, "TOUCHPAD": S.DS4_SPECIAL_BUTTON_TOUCHPAD}
VALIDOS = set(BOTOES) | set(ESPECIAIS) | {"L2", "R2", "DUP", "DDOWN", "DLEFT", "DRIGHT"}

pad = vg.VDS4Gamepad()
vazio = {"b": frozenset(), "lx": 0.0, "ly": 0.0, "rx": 0.0, "ry": 0.0}
controle = dict(vazio)
mouse = {"x": 0.0, "y": 0.0, "t": 0.0}
ultimo = None


def eixo(neg, pos):
    return (1 if pos else 0) - (1 if neg else 0)


def para_byte(v):
    v = max(-1.0, min(1.0, v))
    return max(0, min(255, round(128 + v * 127)))


def numero(v):
    return max(-1.0, min(1.0, float(v))) if isinstance(v, (int, float)) else 0.0


def direcional(b):
    y = eixo("DUP" in b, "DDOWN" in b)
    x = eixo("DLEFT" in b, "DRIGHT" in b)
    mapa = {(0, -1): D.DS4_BUTTON_DPAD_NORTH, (1, -1): D.DS4_BUTTON_DPAD_NORTHEAST,
            (1, 0): D.DS4_BUTTON_DPAD_EAST, (1, 1): D.DS4_BUTTON_DPAD_SOUTHEAST,
            (0, 1): D.DS4_BUTTON_DPAD_SOUTH, (-1, 1): D.DS4_BUTTON_DPAD_SOUTHWEST,
            (-1, 0): D.DS4_BUTTON_DPAD_WEST, (-1, -1): D.DS4_BUTTON_DPAD_NORTHWEST}
    return mapa.get((x, y), D.DS4_BUTTON_DPAD_NONE)


def aplicar():
    global ultimo
    b = controle["b"]
    rx, ry = controle["rx"], controle["ry"]
    if not rx and not ry and time.monotonic() - mouse["t"] < 0.09:
        rx, ry = mouse["x"], mouse["y"]
    estado = (para_byte(controle["lx"]), para_byte(controle["ly"]), para_byte(rx), para_byte(ry), b)
    if estado == ultimo:
        return
    ultimo = estado
    pad.reset()
    pad.left_joystick(estado[0], estado[1])
    pad.right_joystick(estado[2], estado[3])
    for nome in b:
        if nome in BOTOES:
            pad.press_button(BOTOES[nome])
        elif nome in ESPECIAIS:
            pad.press_special_button(ESPECIAIS[nome])
    if "L2" in b:
        pad.press_button(B.DS4_BUTTON_TRIGGER_LEFT)
        pad.left_trigger(255)
    if "R2" in b:
        pad.press_button(B.DS4_BUTTON_TRIGGER_RIGHT)
        pad.right_trigger(255)
    pad.directional_pad(direcional(b))
    pad.update()


async def ciclo():
    while True:
        aplicar()
        await asyncio.sleep(1 / 120)


async def conexao(ws):
    print(">> Salinha conectada! Quando a dona passar o controle, os comandos dele chegam aqui.")
    try:
        async for texto in ws:
            try:
                m = json.loads(texto)
            except ValueError:
                continue
            if isinstance(m.get("pad"), dict):
                p = m["pad"]
                nomes = p.get("b") if isinstance(p.get("b"), list) else []
                controle.update(b=frozenset(n for n in nomes if n in VALIDOS), lx=numero(p.get("lx")),
                                ly=numero(p.get("ly")), rx=numero(p.get("rx")), ry=numero(p.get("ry")))
            elif isinstance(m.get("mx"), (int, float)) and isinstance(m.get("my"), (int, float)):
                y = -m["my"] if INVERTER_MOUSE_Y else m["my"]
                mouse.update(x=m["mx"] * SENSIBILIDADE_MOUSE, y=y * SENSIBILIDADE_MOUSE, t=time.monotonic())
    finally:
        controle.update(vazio)
        mouse["t"] = 0
        print(">> Salinha desconectada. Soltei todos os botoes.")


async def principal():
    # So aceita a Salinha aberta pelo link dela no GitHub Pages
    # (https://SEU-USUARIO.github.io), no Netlify, ou como arquivo neste computador.
    origens = ["null", None,
               re.compile(r"https://[a-z0-9-]+\.github\.io"),
               re.compile(r"https://[a-z0-9-]+\.netlify\.app")]
    async with serve(conexao, "127.0.0.1", PORTA, origins=origens):
        print("==============================================")
        print("  Controle virtual da Salinha LIGADO")
        print("  Deixe esta janela aberta enquanto jogam.")
        print("==============================================")
        await ciclo()


if __name__ == "__main__":
    try:
        asyncio.run(principal())
    except OSError:
        print("A porta 8765 ja esta em uso. Feche a outra janela do controle e tente de novo.")
        input("Aperte Enter para fechar...")
    except KeyboardInterrupt:
        pass
