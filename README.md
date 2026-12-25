# widget-soundcore-pour-modes-d-ecoute

« Modes Liberty » : une petite appli Android (8 ou plus) avec un widget pour passer les **Soundcore Liberty 5 Pro**
en anti-bruit ou en transparence. Deux formats : 2×1 (côte à côte) et 1×2 (l'un sous l'autre).

![Aperçu](docs/apercu.png)

Chaque appui ouvre une courte connexion Bluetooth, change le mode, le relit puis se déconnecte.
L'appli Soundcore doit être fermée à ce moment-là.

**État :** testé avec des écouteurs simulés et dans un Android simulé, pas encore sur du vrai matériel.

## Compiler

    apt install aapt apksigner zipalign dalvik-exchange
    # android-all-14-robolectric-10818077.jar (org.robolectric:android-all, Maven Central)
    export ANDROID_JAR=/chemin/android-all-14-robolectric-10818077.jar
    export KEY_PASS=...   # mot de passe de signature.p12
    ./build.sh            # crée ModesLiberty.apk
    ./test.sh

`signature.p12` (la clé de signature) n'est pas dans le dépôt et doit rester privée. Sans elle, `build.sh` en crée une
nouvelle, et il faut alors désinstaller l'ancienne version avant d'installer la nouvelle.

## Sources du protocole

[OpenSCQ30](https://github.com/Oppzippy/OpenSCQ30), [soundbar-macos](https://github.com/jspajic/soundbar-macos) et
[AnkerX](https://github.com/leluo123/AnkerX). Projet non affilié à Anker ou Soundcore.
