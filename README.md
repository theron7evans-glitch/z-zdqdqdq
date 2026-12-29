# Player Damage Dummy — Fabric 1.21.1

**État : code source non compilé et non testé en jeu.** La syntaxe Java est contrôlée et les noms
de méthodes Minecraft ont été recherchés dans les tables Yarn 1.21.1, mais les types ne sont
vérifiés qu'à la compilation.

## Obtenir le JAR

### Option A : GitHub (rien à installer)
1. Créer un dépôt sur github.com et y envoyer tout le contenu de ce dossier.
2. Vérifier que `.github/workflows/build.yml` est présent (dossier caché sur certains PC ;
   sinon : Add file > Create new file, taper ce chemin et coller le contenu).
3. Onglet Actions > build > attendre la coche verte > télécharger `damagedummy-jar`.
4. Prendre `damagedummy-1.0.0.jar` (pas celui en `-sources`).

### Option B : sur son PC
Installer un JDK 21 et Gradle 8.10, puis `gradle build`. Le JAR est dans `build/libs/`.

Si la compilation échoue, copier le message d'erreur complet pour correction.

## Installation
Installer Fabric Loader pour 1.21.1, puis placer Fabric API et le JAR dans `mods/`
(client et serveur en multijoueur).

## Utilisation
- Objet « Mannequin de dégâts » (onglet Combat, ou porte-armure + lingot de fer).
- Clic droit sur le mannequin : équipement, statistiques, boutons Soigner / Réinit.
- Commandes (opérateur) : `/dummy spawn|remove|heal|reset|stats`, `/dummy skin <pseudo>`.
  Elles visent le mannequin regardé, sinon le plus proche (8 blocs).

## Choix techniques
- `heal` rend les PV ; `reset` rend les PV **et** remet les statistiques à zéro (test 7).
- Aucune réparation d'objet. `remove` fait tomber l'équipement au sol.
- Dégâts des monstres ajustés à la difficulté, comme pour un joueur (0 en Paisible).
- Bouclier levé en permanence (face au mannequin) ; une hache le désactive 5 s.
- Les armes tenues ne s'usent pas : le mannequin n'attaque jamais.
- Mort dans le vide : retour à son point d'origine.
- Skin : skin d'un compte Minecraft (connexion nécessaire), Steve sinon.

## Limites
Un mod qui cible uniquement les joueurs (`PlayerEntity`) n'agira pas sur le mannequin :
il n'est pas un joueur, il reproduit ses défenses.

## Tests à faire en jeu (difficulté Normale)
| # | Test | Attendu |
|---|------|---------|
| 1 | Épée, sans armure | dégâts normaux, recul |
| 2 | Armure en diamant | dégâts réduits, durabilité en baisse |
| 3 | Frapper jusqu'à la casse (armure presque usée, Réinit. au besoin) | la pièce disparaît |
| 4 | Bouclier, frappe de face puis à la hache | blocage, usure, désactivation |
| 5 | TNT | dégâts et projection |
| 6 | Chute de 10 blocs sans armure | environ 7 PV perdus |
| 7 | Réinit. | 20 PV, équipement conservé, durabilité inchangée |

À vérifier aussi : mort puis soin, sauvegarde après rechargement du monde.
