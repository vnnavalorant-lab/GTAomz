# Omz + Crystal + Lily + Roxy – mobs Forge 1.20.1 com animações idle / walk / run / attack

Converti o `.fbx` (Meshy + Mixamo: 8.425 vértices, 23 ossos) para um formato próprio
(`assets/onesie/models/entity/omz.bin`) e escrevi um renderer com skinning em CPU,
porque o Forge/vanilla não leem FBX e o GeckoLib só aceita modelos de cubos.

## Como compilar
1. Baixe o **MDK 1.20.1-47.x** em files.minecraftforge.net e extraia.
2. Copie por cima do MDK: a pasta `src/`, `build.gradle`, `gradle.properties`, `settings.gradle`
   (mantenha o `gradlew`, `gradlew.bat` e a pasta `gradle/` do MDK).
3. `./gradlew runClient` para testar, `./gradlew build` para gerar o .jar em `build/libs/`.
4. No jogo: aba Ovos de Geração → **Omz**, **Crystal**, **Lily** ou **Roxy**, ou `/summon onesie:<nome>` (omz, crystal, lily, roxy).
Requer JDK 17.

**GitHub Actions:** `.github/workflows/build.yml` compila a cada push/PR (JDK 17 + Gradle 8.1.1) e publica o `.jar` como artefato `onesie-mod-jar`.

## Entidades
| Entidade | ID | Modelo / textura |
|---|---|---|
| Omz | `onesie:omz` | `models/entity/omz.bin`, `textures/entity/omz.png` |
| Crystal | `onesie:crystal` | `models/entity/crystal.bin` (FBX Meshy+Mixamo, 23 ossos, 16.859 vértices), `textures/entity/crystal.png` (2048², reduzida de 4096²) |
| Lily (gata rosa) | `onesie:lily` | `models/entity/lily.bin` (10.093 vértices), `textures/entity/lily.png` (2048²) |
| Roxy (dragão vermelho) | `onesie:roxy` | `models/entity/roxy.bin` (8.994 vértices), `textures/entity/roxy.png` (2048²) |

Todas herdam de `BrawlerEntity` e usam o mesmo `BrawlerRenderer`; o que muda é só o `.bin`, a textura e os atributos
(`<Nome>Entity.createAttributes()`).

## Morph
Transforma o jogador visualmente em uma das entidades, com as mesmas animações (idle / walk / run; golpe ao balançar o braço).
| Comando | O que faz |
|---|---|
| `/morph <omz\|crystal\|lily\|roxy>` | morpha você mesmo (qualquer jogador) |
| `/morph <entidade> <jogadores>` | morpha outros (precisa de permissão 2: op/cheats) |
| `/unmorph [jogadores]` | desfaz |

O morph fica salvo no jogador (sobrevive a morte, relogar e reiniciar) e é sincronizado para todos por pacote
(`MorphSyncPacket`). Limitações (é um sistema simples): é só visual — hitbox, altura dos olhos e velocidade continuam
os do jogador; a etiqueta de nome do jogador não é desenhada; o modelo usa a escala 1.0 (1,8 blocos) para casar com a
hitbox (`MORPH_SCALE` em `MorphClientEvents`). Em primeira pessoa o braço some.

## Comportamento
- Parado/vagando: **idle** · andando: **walk** · rápido (perseguindo): **run**
- Ataque: **Punch_Combo_1** (44 ticks); o dano sai nos ticks 13 e 27 (golpes dos frames 19 e 40).
- A fase da passada avança pela distância andada (sem pés patinando).

## Ajustes rápidos
| O que | Onde |
|---|---|
| Vida / velocidade / dano | `OmzEntity.createAttributes()` |
| Ticks em que o soco acerta | `OmzEntity.HIT_TICKS` |
| Pés escorregando | `stride` em `tools/export_model.py` (walk 1.7 / run 2.1 blocos por ciclo) e rode o script |
| Limite walk→run | `OnesieRenderer.WALK_RUN_SPLIT` |
| Tamanho dos mobs | `BrawlerEntity.SCALE` (1.5 = 2,7 blocos de altura): escala hitbox, render, sombra, alcance do soco e passada de uma vez |

`tools/export_model.py <fbx> <saida.bin> [altura]` regenera um `.bin` a partir do FBX (Python + numpy, sem Blender).
A passada de walk/run agora é medida pelo deslizamento dos pés (os clipes do Mixamo são "in place"); para a Crystal deu
1,52 blocos/ciclo (walk) e 2,23 (run). `tools/preview_crystal.png` mostra as poses.
Sem spawn natural: para isso falta um biome modifier em `data/`.
