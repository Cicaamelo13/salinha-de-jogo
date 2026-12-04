# Salinha de jogo - controle virtual (etapa 2)
# Roda no notebook onde o PS5 aparece (chiaki-ng ou PS Remote Play).
# Recebe as teclas e o mouse de quem joga pela Salinha e aperta os botoes
# de controles virtuais (PlayStation e Xbox), que o computador enxerga como controles de verdade.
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

def instalar_driver():
    """Abre o instalador do ViGEmBus (o driver que cria os controles virtuais).
    No .exe ele vem junto; rodando pelo Python, vem dentro do pacote vgamepad."""
    import os
    import platform
    import subprocess
    arq = "x64" if platform.machine().endswith("64") else "x86"
    base = getattr(sys, "_MEIPASS", None)
    if not base:
        try:
            import importlib.util
            base = os.path.dirname(os.path.dirname(importlib.util.find_spec("vgamepad").origin))
        except Exception:
            return False
    msi = os.path.join(base, "vgamepad", "win", "vigem", "install", arq, "ViGEmBusSetup_" + arq + ".msi")
    if not os.path.exists(msi):
        return False
    print("Falta o driver do controle virtual (ViGEmBus). Vou abrir o instalador:")
    print("aceite, clique em Next ate o fim e depois em Finish.")
    subprocess.call(["msiexec", "/i", msi])
    return True


def carregar():
    import vgamepad
    from websockets.asyncio.server import serve as servidor
    return vgamepad, servidor


try:
    vg, serve = carregar()
except ImportError:
    print("Faltam pecas. Rode o arquivo 'Iniciar controle.bat' em vez deste.")
    input("Aperte Enter para fechar...")
    sys.exit(1)
except Exception:
    # o vgamepad nao achou o driver: instala e tenta de novo
    for nome in [m for m in sys.modules if m.startswith("vgamepad")]:
        del sys.modules[nome]
    try:
        if not instalar_driver():
            raise RuntimeError("instalador nao encontrado")
        vg, serve = carregar()
    except Exception as erro:
        print("Nao consegui ligar o controle virtual:", erro)
        print("Instale o ViGEmBus pelo site https://github.com/nefarius/ViGEmBus/releases e abra de novo.")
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

# Cria um controle de PlayStation (DS4) e um de Xbox ao mesmo tempo, os dois apertando
# os mesmos botões. Assim funciona com o chiaki-ng / PS Remote Play e também com o app
# do Xbox, Steam, jogos de PC e emuladores, sem precisar escolher nada.
# Pra usar só um deles, troque por "ps" ou "xbox".
CONTROLES = "ambos"

XB = vg.XUSB_BUTTON
XBOX = {
    "CROSS": XB.XUSB_GAMEPAD_A, "CIRCLE": XB.XUSB_GAMEPAD_B,
    "SQUARE": XB.XUSB_GAMEPAD_X, "TRIANGLE": XB.XUSB_GAMEPAD_Y,
    "L1": XB.XUSB_GAMEPAD_LEFT_SHOULDER, "R1": XB.XUSB_GAMEPAD_RIGHT_SHOULDER,
    "L3": XB.XUSB_GAMEPAD_LEFT_THUMB, "R3": XB.XUSB_GAMEPAD_RIGHT_THUMB,
    "OPTIONS": XB.XUSB_GAMEPAD_START, "CREATE": XB.XUSB_GAMEPAD_BACK, "TOUCHPAD": XB.XUSB_GAMEPAD_BACK,
    "PS": XB.XUSB_GAMEPAD_GUIDE,
    "DUP": XB.XUSB_GAMEPAD_DPAD_UP, "DDOWN": XB.XUSB_GAMEPAD_DPAD_DOWN,
    "DLEFT": XB.XUSB_GAMEPAD_DPAD_LEFT, "DRIGHT": XB.XUSB_GAMEPAD_DPAD_RIGHT,
}

pads = []
if CONTROLES in ("ambos", "ps"):
    pads.append(("ps", vg.VDS4Gamepad()))
if CONTROLES in ("ambos", "xbox"):
    try:
        pads.append(("xbox", vg.VX360Gamepad()))
    except Exception as erro:
        print("Não consegui criar o controle de Xbox:", erro)
vazio = {"b": frozenset(), "lx": 0.0, "ly": 0.0, "rx": 0.0, "ry": 0.0, "lt": 0.0, "rt": 0.0}
controle = dict(vazio)
mouse = {"x": 0.0, "y": 0.0, "t": 0.0}
ultimo = None


def eixo(neg, pos):
    return (1 if pos else 0) - (1 if neg else 0)


def para_byte(v):
    v = max(-1.0, min(1.0, v))
    return max(0, min(255, round(128 + v * 127)))


def para_xbox(v):
    v = max(-1.0, min(1.0, v))
    return max(-32768, min(32767, round(v * 32767)))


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


def aplicar_ps(pad, lx, ly, rx, ry, b, lt, rt):
    pad.reset()
    pad.left_joystick(para_byte(lx), para_byte(ly))
    pad.right_joystick(para_byte(rx), para_byte(ry))
    for nome in b:
        if nome in BOTOES:
            pad.press_button(BOTOES[nome])
        elif nome in ESPECIAIS:
            pad.press_special_button(ESPECIAIS[nome])
    # gatilhos analógicos: com controle de verdade chegam de 0 a 1; no teclado, apertado = 1
    if lt > 0.1:
        pad.press_button(B.DS4_BUTTON_TRIGGER_LEFT)
    if rt > 0.1:
        pad.press_button(B.DS4_BUTTON_TRIGGER_RIGHT)
    pad.left_trigger(round(lt * 255))
    pad.right_trigger(round(rt * 255))
    pad.directional_pad(direcional(b))
    pad.update()


def aplicar_xbox(pad, lx, ly, rx, ry, b, lt, rt):
    pad.reset()
    # no Xbox o eixo vertical é ao contrário: para cima é positivo
    pad.left_joystick(para_xbox(lx), para_xbox(-ly))
    pad.right_joystick(para_xbox(rx), para_xbox(-ry))
    for nome in b:
        if nome in XBOX:
            pad.press_button(XBOX[nome])
    pad.left_trigger(round(lt * 255))
    pad.right_trigger(round(rt * 255))
    pad.update()


def aplicar():
    global ultimo
    b = controle["b"]
    rx, ry = controle["rx"], controle["ry"]
    if not rx and not ry and time.monotonic() - mouse["t"] < 0.09:
        rx, ry = mouse["x"], mouse["y"]
    lx, ly = controle["lx"], controle["ly"]
    lt = max(controle["lt"], 1.0 if "L2" in b else 0.0)
    rt = max(controle["rt"], 1.0 if "R2" in b else 0.0)
    estado = (round(lx, 3), round(ly, 3), round(rx, 3), round(ry, 3), b, round(lt, 2), round(rt, 2))
    if estado == ultimo:
        return
    ultimo = estado
    for tipo, pad in pads:
        try:
            (aplicar_ps if tipo == "ps" else aplicar_xbox)(pad, lx, ly, rx, ry, b, lt, rt)
        except Exception as erro:
            print("Erro no controle", tipo, erro)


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
                                ly=numero(p.get("ly")), rx=numero(p.get("rx")), ry=numero(p.get("ry")),
                                lt=max(0.0, numero(p.get("lt"))), rt=max(0.0, numero(p.get("rt"))))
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
        print("  Controle virtual da Salinha LIGADO (" + " + ".join("PlayStation" if t == "ps" else "Xbox" for t, _ in pads) + ")")
        print("  Deixe esta janela aberta enquanto jogam.")
        print("==============================================")
        await ciclo()


if __name__ == "__main__":
    try:
        asyncio.run(principal())
    except OSError:
        print("A porta 8765 ja esta em uso. Feche a outra janela do controle e tente de novo.")
        input("Aperte Enter para fechar...")
    except Exception as erro:
        print("Deu um erro no controle virtual:", erro)
        input("Aperte Enter para fechar...")
    except KeyboardInterrupt:
        pass
