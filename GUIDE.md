# Penguin Mod - Player Guide

![icon](src/main/resources/assets/penguinmod/icon.png)

## Finding penguins
Penguins live in snowy and icy biomes (snowy plains, ice spikes, snowy taiga, snowy slopes/beaches,
frozen rivers, peaks, groves, frozen oceans). They spawn in groups of 2-5 when new chunks are generated.
In creative you can use the **Penguin Spawn Egg** (Spawn Eggs tab) or `/summon penguinmod:penguin`.

## Taming a penguin
1. Take a **raw cod** and **drop it** (Q) near a grown-up penguin (within about 8 blocks).
2. The penguin waddles over and picks it up.
3. It holds the cod in its beak for **1 second**.
4. It eats the cod, hearts appear, and it switches to the **tamed model** (with the backpack).

Good to know:
* Only **adult** penguins pick up cod. **Baby penguins ignore it** and can't be tamed.
* The penguin takes one cod; the rest of a dropped stack stays on the ground.
* Only cod works for taming (salmon is for breeding only).
* Tamed penguins stay tamed, even after you leave and come back to the world.
* **Tamed penguins follow you** (the player who tamed them). They swim to you, slide to you on ice and teleport to you if you get more than ~24 blocks away.
* A penguin that is in love mode ignores dropped cod so it doesn't interrupt breeding.

## Backpack and mouth slot
**Crouch + right-click your tamed penguin** (with anything in your hand except cod/salmon) to open its inventory:
* **4 backpack slots** (the 2x2 square on its belly) - store anything you like.
* **1 mouth slot** (the square on its beak) - whatever you put in there is shown **in 3D in the penguin's
  mouth** and stays there until you take it out.
* Shift-click moves items between the penguin and your inventory. Everything is saved with the penguin and
  **drops if the penguin dies**.
* Only the player who tamed the penguin can open it.
* The mouth takes **food and other items such as tools, swords and totems - but no blocks**. The item is held
  **sideways across the beak** (tools lie flat).

**Totem of Undying in the mouth:** if the penguin would die, the totem is used up (just like for a player):
it keeps half a heart and gets regeneration, absorption and fire resistance. **Only one totem is used** - if the
mouth holds a stack of totems (e.g. with a stack-size mod) the rest stay; otherwise a spare totem from the
backpack moves into the mouth. (Doesn't help against `/kill` or the void.)

**Sword in the mouth:** a tamed penguin with a sword in its mouth attacks hostile mobs near it (not creepers) and
stays within about 24 blocks of you. The sword wears down with every hit and breaks like normal. Damage depends on
the sword (wood/gold 4, stone 5, iron 6, diamond 7, netherite 8).
This can be switched off: open `config/penguinmod.json` and set `"penguinsAttackWithSword": false`
(restart the game/server afterwards).

## Tame limit and sitting
* You can have at most **2 tamed penguins** at a time. While you have 2, penguins ignore dropped cod
  (you'll see a message). If one dies you can tame another. (Penguins in unloaded chunks aren't counted.)
* **Right-click your tamed penguin with an empty hand** to make it **sit** (it won't move at all).
  Right-click again and it follows you again. It also stands up if it gets hurt or ends up in water.

## How penguins move
* They wander around on **any** block (grass, snow, ice, stone...) and sometimes go for a swim.
* **On ice** they flop onto their belly and **slide**, steering as they go: lazy curves, turning away from walls and
  the edge of the ice. A tamed penguin steers towards you. Then it stands back up.
* They **swim and dive** underwater (they can't drown), flap their flippers, and climb back out onto the shore.

## Breeding
Breeding is unchanged: **right-click** two adult penguins with **raw cod or salmon** (hold it in your
hand, don't drop it). Hearts appear and a baby penguin is born. Tamed and untamed penguins breed the
same way (a sitting penguin has to be told to stand first). Babies are always untamed and grow up in about 20 minutes (feed them to speed it up).

Tip: held cod also makes penguins follow you.

## Commands (creative / cheats)
* `/summon penguinmod:penguin ~ ~ ~` - an untamed penguin
* `/summon penguinmod:penguin ~ ~ ~ {Tamed:1b}` - a tamed penguin
* `/summon penguinmod:penguin ~ ~ ~ {Tamed:1b,Age:-24000}` - a tamed baby (shows the plain baby model)

## Troubleshooting
* *Penguin ignores the cod:* it must be an adult, untamed, not in love mode, and the cod needs about 2 seconds
  after dropping before it can be picked up.
* *Black/pink textures:* `penguin.png` and `tamed_penguin.png` both have to be 1024x1024.
* *Changing the tamed look:* edit `blockbench/tamed_penguin.bbmodel`, then run
  `python3 tools/generate_tamed_model.py` and rebuild.

## Sounds, sleeping and other cute stuff
* **Sleeping:** if you leave a tamed penguin **sitting for 30 seconds** it falls asleep - head droops, slow breathing,
  **snoring** and **drool** dripping from its beak. Right-click it (or hurt it) and it wakes up with a yawn.
* **Swimming:** the penguin swims lying flat, **pitches up and down** as it swims up or dives, and blows
  **bubbles** (with bubbly sounds). The swim pose only starts when it is **fully under water** - at the surface it
  stays upright and paddles with its feet and flippers.
* **Idle:** standing still, penguins sometimes wiggle (with a chirp), flap their flippers (with flappy sounds) and
  look around. Belly-sliding comes with a happy chirp and a snowy swish.

## Animations
Penguins waddle with a little hop, bob their head against the waddle, flap their flippers while walking (and in
excited bursts when standing still), wag their tail, wobble while belly-sliding, paddle and kick while swimming
and breathe while sitting. Changing poses (standing / sliding / swimming / sitting) blend smoothly.
