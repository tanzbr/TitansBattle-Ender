#!/usr/bin/env python3
"""Generate language blocks for Glad/MiniGlad event YAMLs."""

from pathlib import Path

GAMES_DIR = Path(r"C:\Users\tanz\Documents\ftp\1\newclan\TitansBattle\games")

GLAD_FILES = {
    "Gladiador-Nethpot.yml": "Nethpot",
    "Gladiador-SMP.yml": "SMP",
    "Gladiador-Bullet.yml": "Bullet",
}

MINIGLAD_FILES = {
    "MiniGlad-CPvP.yml": "CPvP",
    "MiniGlad-DimaSMP.yml": "DimaSMP",
    "MiniGlad-Hardcore.yml": "Hardcore",
    "MiniGlad-Maces.yml": "Maces",
    "MiniGlad-Machadinha.yml": "Machadinha",
    "MiniGlad-Nethpot.yml": "Nethpot",
    "MiniGlad-Projeteis.yml": "Projetéis",
}


def build_language(event_name: str, accent: str, tag: str, mode: str, reward: str, kill_bonus: str, title_fight: str, bossbar: str) -> str:
    header = f"<{accent}><b>{event_name}</b></{accent}> <dark_gray>|</dark_gray> <yellow>{mode}</yellow>"
    return f"""language:
  starting_game: |
    !!broadcast

    {header}
    
    <dark_gray>»</dark_gray> <gray>Para participar, digite</gray> <white>/evento</white> <gray>e use o NPC.</gray>
    <dark_gray>»</dark_gray> <gray>Clãs:</gray> <aqua>{{3}}</aqua> <dark_gray>(mín. {{1}})</dark_gray>
    <dark_gray>»</dark_gray> <gray>Jogadores:</gray> <aqua>{{4}}</aqua> <dark_gray>(mín. {{2}})</dark_gray>
    <dark_gray>»</dark_gray> <gray>Fogo amigo:</gray> <red>Não</red> <dark_gray>|</dark_gray> <gray>Kit:</gray> <green>Fixo</green>
    <dark_gray>»</dark_gray> <gray>Recompensa:</gray> <green>{reward}</green>
    <dark_gray>»</dark_gray> <gray>Liga:</gray> <gold>1º {{5}}</gold><gray>,</gray> <yellow>2º {{6}}</yellow><gray>,</gray> <aqua>3º {{7}}</aqua> <dark_gray>| {kill_bonus}</dark_gray>
    <dark_gray>»</dark_gray> <gray>Início em</gray> <aqua>{{0}}s</aqua>

  title:
    fight: '{title_fight}'
  new_killer: |
    !!broadcast

    <dark_gray>»</dark_gray> <{accent}><bold>KILLER</bold></{accent}> <gray>O jogador</gray> <red>{{0}}</red> <gray>se tornou o novo killer por matar mais jogadores!</gray>

  preparation_over: |
    !!broadcast

    {header}
    
    <dark_gray>»</dark_gray> <gray>Clãs:</gray> <aqua>{{0}}</aqua> <dark_gray>(mín. {{1}})</dark_gray>
    <dark_gray>»</dark_gray> <gray>Jogadores:</gray> <aqua>{{2}}</aqua> <dark_gray>(mín. {{3}})</dark_gray>
    <dark_gray>»</dark_gray> <{accent}>Os clãs podem se matar. Boa sorte!</{accent}>

  killed_by: '!!broadcast <dark_gray>»</dark_gray> <{accent}><bold>{tag}</bold></{accent}> <gray>O jogador</gray> <red>{{0}}</red><dark_gray>({{1}})</dark_gray> <gray>foi eliminado por</gray> <red>{{2}}</red><dark_gray>({{3}})</dark_gray> <gray>usando</gray> <white>{{4}}</white> <dark_gray>(/evento)</dark_gray>'
  died_by_himself: '!!broadcast <dark_gray>»</dark_gray> <{accent}><bold>{tag}</bold></{accent}> <gray>O jogador</gray> <red>{{0}}</red> <gray>morreu sozinho!</gray> <dark_gray>(/evento)</dark_gray>'
  cancelled: |
    !!broadcast

    {header}
    
    <dark_gray>»</dark_gray> <red>O evento foi cancelado pela equipe.</red>

  game_expired: |
    !!broadcast

    {header}
    
    <dark_gray>»</dark_gray> <red>O tempo do evento expirou. Não houve ganhadores.</red>

  who_won: |
    !!broadcast

    {header}
    
    <dark_gray>»</dark_gray> <gray>Clã vencedor:</gray> <aqua>{{0}}</aqua>
    <dark_gray>»</dark_gray> <gray>Abates do clã:</gray> <red>{{1}}</red>
    <dark_gray>»</dark_gray> <gray>Jogadores do clã:</gray> <aqua>{{2}}</aqua>
    <dark_gray>»</dark_gray> <gray>Duração:</gray> <aqua>{{3}} minutos</aqua>
    <dark_gray>»</dark_gray> <green>Parabéns aos ganhadores!</green>

  who_won_freeforall_podium: |
    !!broadcast

    {header}
    
    <dark_gray>»</dark_gray> <gold><bold>1º LUGAR</bold></gold> <gray>-</gray> <gold>{{0}}</gold> <dark_gray>+{{1}} pontos</dark_gray>
    <dark_gray>   </dark_gray> <gray>Jogadores:</gray> <aqua>{{2}}</aqua> <dark_gray>|</dark_gray> <gray>Abates:</gray> <red>{{3}}</red> <dark_gray>+{{4}} pontos</dark_gray>
    
    <dark_gray>»</dark_gray> <yellow><bold>2º LUGAR</bold></yellow> <gray>-</gray> <yellow>{{5}}</yellow> <dark_gray>+{{6}} pontos</dark_gray>
    <dark_gray>   </dark_gray> <gray>Jogadores:</gray> <aqua>{{7}}</aqua> <dark_gray>|</dark_gray> <gray>Abates:</gray> <red>{{8}}</red> <dark_gray>+{{9}} pontos</dark_gray>
    
    <dark_gray>»</dark_gray> <aqua><bold>3º LUGAR</bold></aqua> <gray>-</gray> <aqua>{{10}}</aqua> <dark_gray>+{{11}} pontos</dark_gray>
    <dark_gray>   </dark_gray> <gray>Jogadores:</gray> <aqua>{{12}}</aqua> <dark_gray>|</dark_gray> <gray>Abates:</gray> <red>{{13}}</red> <dark_gray>+{{14}} pontos</dark_gray>
    
    <dark_gray>»</dark_gray> <gray>Killer:</gray> <red>{{16}}</red> <dark_gray>({{17}} kills)</dark_gray>
    <dark_gray>»</dark_gray> <gray>Duração:</gray> <green>{{15}} minutos</green>
    <dark_gray>»</dark_gray> <green>Parabéns aos ganhadores!</green>

  group_defeated: |
    !!broadcast

    {header}
    
    <dark_gray>»</dark_gray> <gray>O clã</gray> <aqua>{{0}}</aqua> <gray>perdeu seu último membro e foi</gray> <red>eliminado</red><gray>.</gray>

  not_enough_participants: |
    !!broadcast

    {header}
    
    <dark_gray>»</dark_gray> <red>Não foi possível iniciar o evento.</red>
    <dark_gray>»</dark_gray> <gray>Clãs ou jogadores insuficientes.</gray>

  game_started: |
    !!broadcast

    {header}
    
    <dark_gray>»</dark_gray> <gray>Clãs participando:</gray> <aqua>({{2}})</aqua> <dark_gray>- {{1}}</dark_gray>
    <dark_gray>»</dark_gray> <gray>Jogadores participando:</gray> <aqua>{{3}}</aqua>
    <dark_gray>»</dark_gray> <gray>Os clãs possuem</gray> <yellow>{{0}}s</yellow> <gray>para se prepararem.</gray>

  game_info: |
    !!broadcast

    {header}
    <dark_gray>»</dark_gray> <gray>Evento em andamento. Para assistir use</gray> <aqua>/evento</aqua>
    <dark_gray>»</dark_gray> <gray>Clãs participando:</gray> <aqua>({{1}})</aqua> <dark_gray>- {{2}}</dark_gray>
    <dark_gray>»</dark_gray> <gray>Jogadores participando:</gray> <aqua>{{0}}</aqua>
    <dark_gray>»</dark_gray> <gray>Tempo decorrido:</gray> <yellow>{{3}}m</yellow>

  deathmatch_started: |
    !!broadcast

    {header}
    <dark_gray>»</dark_gray> <{accent}>O <underlined>Deathmatch</underlined> começou! Todos os jogadores foram potados.</{accent}>

  minigame_kill_the_killer_started: |

    <{accent}><bold>MATE O KILLER</bold></{accent}>
    <gray>Mate o jogador</gray> <red>{{0}}</red> <gray>nos próximos 3 minutos e ganhe pontos extras.</gray>

  minigame_kill_the_killer_ended: |

    <{accent}><bold>MATE O KILLER</bold></{accent}>
    <gray>O jogador</gray> <red>{{0}}</red> <gray>matou o killer</gray> <red>{{1}}</red> <gray>e ganhou</gray> <green>{{2}} pontos de liga</green> <gray>para o clã</gray> <green>{{3}}</green><gray>!</gray>

  minigame_kill_the_killer_bossbar: '{bossbar}'
"""


def patch_file(filename: str, mode: str, glad: bool) -> None:
    path = GAMES_DIR / filename
    text = path.read_text(encoding="utf-8")
    marker = "language:"
    idx = text.rfind(marker)
    if idx == -1:
        raise RuntimeError(f"language block not found in {filename}")

    if glad:
        block = build_language(
            "Gladiador", "dark_red", "GLADIADOR", mode,
            "500K Coins", "+2/kill", "&4&lLutem!",
            "&4&lMATE O KILLER &f{0} &7- &a&l+{1} PONTOS &8({2})",
        )
    else:
        block = build_language(
            "MiniGlad", "red", "MINIGLAD", mode,
            "100K Coins", "+1/kill", "&c&lLutem!",
            "&c&lMATE O KILLER &f{0} &7- &a&l+{1} PONTOS &8({2})",
        )

    path.write_text(text[:idx] + block, encoding="utf-8")
    print(f"Updated {filename}")


def main() -> None:
    for file, mode in GLAD_FILES.items():
        patch_file(file, mode, glad=True)
    for file, mode in MINIGLAD_FILES.items():
        patch_file(file, mode, glad=False)


if __name__ == "__main__":
    main()
