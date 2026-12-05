# Time log tracker

Application de suivi de temps.

## Spécification fonctionnelle

### Logger une tâche

L'application ouvre une interface de saisie. Avec un input text, préremplit avec l'heure actuelle. Un autre input text "tâche" focus par défaut, à la validation avec entré, la tâche et l'heure saisie sont loggé dans un fichier.
Les deux inputs sont sur la même ligne.
L'input text de tâche a un système d'autocomplete, avant la saisie de text l'autocomplete propose les 10 dernières entrées (uniques, sans pause/fin, dans l'ordre chronologique inverse). Lors de la saisie, l'autocomplete propose des matchs à partir des entrées des 5 derniers jours.
La navigation dans les valeurs d'autocomplete se fait avec les touches haut/bas ou au clic. Dès la sélection (flèche ou clic), le champ tâche se remplit automatiquement. La touche Entrée provoque toujours l'enregistrement dans le log.
Le champ heure supporte la navigation : haut/bas ajuste ±1 minute, Ctrl+haut/Ctrl+bas ajuste ±10 minutes.
L'application se ferme automatiquement après avoir loggé une tâche.

### Analyser les logs

L'application peut analyser un fichier de log d'une journée, calculer le temps passé sur chaque tâche.
Les mots clé commençant par "pause" ou "fin" définisse une pause qui n'est pas comptée.

Sortie console, date du jour analysé, une ligne pas tâche, durée cumulée, pourcentage du total, temps total.
Par exemple:
Mercredi 02/12/2026
 2h00 40% Réunion équipe
 1h00 20% Code review PR #42
 2h00 40% Debug API auth

Total: 5h00

Pour un fichier de log suivant :
10h00 Réunion équipe
11h00 Code review PR #42
11h30 pause
13h30 Réunion équipe
14h30 Debug API auth
16h30 Code review PR #42
17h00 fin

#### Cas multi fichier

Faire le cumul sur tous les fichiers.

#### Paramètre -ftd

Si pas de fichier en parametre mais "-fdt" passer l'analyse en mode "feuille de temps" c'est à dire, analyser chaque fichier de la semaine en cours du lundi au dimanche et faire le cumul total, afficher chaque jour et le total. Si un fichier n'existe pas, ignore le jour.
Si une date est donnée avec le parametre (exemple -fdt2026-12-02), analyser toute la semaine contenant ce jour (du 2026-11-30 au 2026-12-06).
Si un modificateur set est avec le parametre (exemple -fdt-2 ou -dft+1), analyser la semaine correspondant au chiffre, -1 est la semaine derniere, +1 la semaine prochaine, etc...

## Spécification technique

### Stack technique

Java 21, maven, swing, la cible est windows uniquement
Le groupId est fr.fonkisoft.productivity
Le artifactId est timelogtracker
Le répertoire racine du projet est le répertoire courant.

### Persistance des données

Les fichiers de log sont stockés dans un fichier par jour, formaté yyyy-MM-dd.txt
Les fichiers sont dans le répertoire timelogtracker dans la variable d’environnement "APPDATA".

### Autres décisions

Un seul jar, sans argument il ouvre l'interface de saisie.
Avec un ou plusieurs fichier en argument il analyse ce ou ces fichier en tant que log.
Si le log ne fini pas par fin ou pause, terminer par défaut à 18h.
L'interface utilise une fenêtre flottante (JWindow) pour l'autocomplete, positionnée sous le champ tâche.
La fenêtre de saisie mesure 750x280 pixels.
L'application se ferme automatiquement après avoir loggé une tâche.