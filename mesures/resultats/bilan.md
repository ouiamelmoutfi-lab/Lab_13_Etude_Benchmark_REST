# Benchmark REST · Tableaux T0 à T7

## T0 · Configuration

Le benchmark local utilise Java 21, Spring Boot 3.3.13, JMeter 5.6.3, PostgreSQL 17, Prometheus 2.55 et Grafana 11.6. Les trois variantes ont une JVM limitée à 4 processeurs actifs et 1 Gio de tas et utilisent un pool Hikari de 4 à 16 connexions. Podman héberge les outils de mesure et la base de test.

## T1 · Paliers et durée

Une variante tourne à la fois. La campagne initiale utilise 10 threads, 2 secondes de montée et 10 secondes de mesure. La seconde couvre les paliers indiqués, avec 3 secondes de montée et 8 secondes de mesure sur ce poste. D’autres travaux de test locaux ont partagé la machine lors de cette seconde campagne.

## T2 · Débit et latences par variante

| Variante | Scénario | Threads | Req/s | p50 (ms) | p95 (ms) | p99 (ms) | Erreurs (%) |
| --- | --- | --- | --- | --- | --- | --- | --- |
| A | read-heavy | 50 | 72.38 | 216 | 502 | 633 | 0.0 |
| A | read-heavy | 100 | 135.62 | 320 | 925 | 1333 | 0.0 |
| A | read-heavy | 200 | 182.88 | 611 | 2007 | 2670 | 0.0 |
| A | join-filter | 60 | 291.12 | 67 | 232 | 319 | 0.0 |
| A | join-filter | 120 | 381.88 | 121 | 649 | 913 | 0.0 |
| A | mixed | 50 | 297.62 | 126 | 269 | 337 | 0.0 |
| A | mixed | 100 | 251.62 | 273 | 808 | 1091 | 0.0 |
| A | heavy-body | 30 | 185.25 | 76 | 133 | 171 | 0.0 |
| A | heavy-body | 60 | 300.38 | 144 | 335 | 431 | 0.0 |
| C | read-heavy | 50 | 216.38 | 149 | 373 | 484 | 0.0 |
| C | read-heavy | 100 | 249.88 | 272 | 861 | 1136 | 0.0 |
| C | read-heavy | 200 | 223.0 | 525 | 1602 | 2153 | 0.0 |
| C | join-filter | 60 | 317.88 | 75 | 237 | 358 | 0.0 |
| C | join-filter | 120 | 230.0 | 108 | 621 | 829 | 0.0 |
| C | mixed | 50 | 216.75 | 151 | 342 | 457 | 0.0 |
| C | mixed | 100 | 237.38 | 297 | 771 | 1003 | 0.0 |
| C | heavy-body | 30 | 192.5 | 92 | 195 | 377 | 0.0 |
| C | heavy-body | 60 | 134.62 | 195 | 462 | 636 | 0.0 |
| D | read-heavy | 50 | 91.25 | 406 | 831 | 1104 | 0.0 |
| D | read-heavy | 100 | 134.25 | 591 | 1266 | 1749 | 0.0 |
| D | read-heavy | 200 | 69.0 | 1414 | 3106 | 4225 | 0.0 |
| D | join-filter | 60 | 296.0 | 125 | 307 | 395 | 0.0 |
| D | join-filter | 120 | 326.12 | 273 | 785 | 1042 | 0.0 |
| D | mixed | 50 | 227.88 | 162 | 375 | 469 | 0.0 |
| D | mixed | 100 | 222.75 | 352 | 931 | 1244 | 0.0 |
| D | heavy-body | 30 | 355.75 | 62 | 115 | 139 | 0.0 |
| D | heavy-body | 60 | 463.12 | 100 | 232 | 306 | 0.0 |

## T3 · JVM et connexions

Instantanés de fin de palier. Le GC représente le temps cumulé indiqué par la JVM. Les valeurs de CPU et de mémoire sont des instantanés.

| Palier | CPU (%) | Tas (Mio) | GC cumulé (s) | Threads JVM | Hikari actives/max |
| --- | --- | --- | --- | --- | --- |
| A-heavy-body-30 | 14.4 | 119.2 | 1.1390 | 230 | 0/16 |
| A-heavy-body-60 | 18.5 | 132.4 | 1.1720 | 230 | 0/16 |
| A-join-filter-120 | 9.9 | 198.5 | 0.9800 | 230 | 0/16 |
| A-join-filter-60 | 20.9 | 198.4 | 0.7070 | 230 | 0/16 |
| A-mixed-100 | 16.8 | 201.5 | 1.1030 | 230 | 0/16 |
| A-mixed-50 | 15.9 | 112.8 | 1.0490 | 230 | 0/16 |
| A-read-heavy-100 | 16.5 | 179.8 | 0.3610 | 130 | 0/16 |
| A-read-heavy-200 | 15.8 | 119.7 | 0.6220 | 230 | 0/16 |
| A-read-heavy-50 | 25.5 | 65.9 | 0.2980 | 81 | 0/16 |
| C-heavy-body-30 | 15.9 | 132.6 | 0.6520 | 230 | 0/16 |
| C-heavy-body-60 | 0.3 | 116.6 | 0.6880 | 230 | 0/16 |
| C-join-filter-120 | 15.6 | 68.0 | 0.5720 | 230 | 0/16 |
| C-join-filter-60 | 6.2 | 79.8 | 0.4820 | 230 | 0/16 |
| C-mixed-100 | 17.0 | 109.9 | 0.6450 | 230 | 0/16 |
| C-mixed-50 | 1.2 | 102.0 | 0.5970 | 230 | 0/16 |
| C-read-heavy-100 | 17.1 | 119.5 | 0.2270 | 131 | 0/16 |
| C-read-heavy-200 | 13.2 | 127.9 | 0.3850 | 230 | 0/16 |
| C-read-heavy-50 | 23.5 | 125.3 | 0.1120 | 81 | 0/16 |
| D-heavy-body-30 | 21.3 | 284.2 | 2.7180 | 230 | 0/16 |
| D-heavy-body-60 | 16.6 | 287.1 | 2.7690 | 230 | 0/16 |
| D-join-filter-120 | 36.6 | 206.5 | 2.3410 | 230 | 0/16 |
| D-join-filter-60 | 33.6 | 336.0 | 1.8310 | 230 | 0/16 |
| D-mixed-100 | 24.2 | 76.3 | 2.6690 | 230 | 0/16 |
| D-mixed-50 | 25.0 | 141.0 | 2.5000 | 230 | 0/16 |
| D-read-heavy-100 | 14.2 | 46.9 | 0.7770 | 131 | 0/16 |
| D-read-heavy-200 | 23.3 | 298.3 | 1.4650 | 230 | 0/16 |
| D-read-heavy-50 | 8.0 | 76.4 | 0.3610 | 81 | 0/16 |

## T4 · Routes join-filter

| Variante | Threads | Opération | Req/s | p95 (ms) | Erreurs (%) |
| --- | --- | --- | --- | --- | --- |
| A | 60 | article par identifiant | 85.5 | 225 | 0.0 |
| A | 60 | filtre catégorie | 205.62 | 234 | 0.0 |
| A | 120 | filtre catégorie | 269.12 | 632 | 0.0 |
| A | 120 | article par identifiant | 112.75 | 653 | 0.0 |
| C | 60 | article par identifiant | 94.25 | 232 | 0.0 |
| C | 60 | filtre catégorie | 223.62 | 242 | 0.0 |
| C | 120 | filtre catégorie | 162.88 | 631 | 0.0 |
| C | 120 | article par identifiant | 67.12 | 586 | 0.0 |
| D | 60 | article par identifiant | 88.0 | 258 | 0.0 |
| D | 60 | filtre catégorie | 208.0 | 320 | 0.0 |
| D | 120 | article par identifiant | 95.5 | 717 | 0.0 |
| D | 120 | filtre catégorie | 230.62 | 811 | 0.0 |

## T5 · Routes mixed

| Variante | Threads | Opération | Req/s | p95 (ms) | Erreurs (%) |
| --- | --- | --- | --- | --- | --- |
| A | 50 | création article | 62.25 | 292 | 0.0 |
| A | 50 | suppression article | 30.5 | 233 | 0.0 |
| A | 50 | liste articles | 119.25 | 269 | 0.0 |
| A | 50 | mise à jour article | 27.75 | 291 | 0.0 |
| A | 50 | mise à jour catégorie | 32.5 | 256 | 0.0 |
| A | 50 | création catégorie | 25.38 | 278 | 0.0 |
| A | 100 | création catégorie | 25.5 | 792 | 0.0 |
| A | 100 | liste articles | 97.38 | 835 | 0.0 |
| A | 100 | mise à jour article | 26.25 | 833 | 0.0 |
| A | 100 | suppression article | 24.5 | 785 | 0.0 |
| A | 100 | mise à jour catégorie | 23.75 | 742 | 0.0 |
| A | 100 | création article | 54.25 | 777 | 0.0 |
| C | 50 | création catégorie | 22.0 | 305 | 0.0 |
| C | 50 | mise à jour catégorie | 20.38 | 377 | 0.0 |
| C | 50 | liste articles | 84.5 | 342 | 0.0 |
| C | 50 | création article | 45.25 | 350 | 0.0 |
| C | 50 | mise à jour article | 21.38 | 326 | 0.0 |
| C | 50 | suppression article | 23.25 | 290 | 0.0 |
| C | 100 | suppression article | 23.5 | 788 | 0.0 |
| C | 100 | liste articles | 97.5 | 786 | 0.0 |
| C | 100 | création catégorie | 24.75 | 763 | 0.0 |
| C | 100 | création article | 43.62 | 720 | 0.0 |
| C | 100 | mise à jour article | 25.12 | 788 | 0.0 |
| C | 100 | mise à jour catégorie | 22.88 | 760 | 0.0 |
| D | 50 | création catégorie | 22.62 | 310 | 0.0 |
| D | 50 | création article | 41.75 | 374 | 0.0 |
| D | 50 | liste articles | 93.62 | 401 | 0.0 |
| D | 50 | mise à jour catégorie | 24.12 | 381 | 0.0 |
| D | 50 | mise à jour article | 22.38 | 352 | 0.0 |
| D | 50 | suppression article | 23.38 | 353 | 0.0 |
| D | 100 | création article | 45.0 | 881 | 0.0 |
| D | 100 | liste articles | 91.75 | 996 | 0.0 |
| D | 100 | mise à jour catégorie | 22.38 | 938 | 0.0 |
| D | 100 | création catégorie | 19.5 | 929 | 0.0 |
| D | 100 | mise à jour article | 21.25 | 852 | 0.0 |
| D | 100 | suppression article | 22.88 | 880 | 0.0 |

## T6 · Incidents

Aucun échec HTTP ou délai d’attente enregistré dans les paliers locaux.

## T7 · Synthèse

À 10 threads, Jersey mène dans READ-heavy et MIXED, tandis que MVC obtient un meilleur débit dans JOIN-filter et HEAVY-body. Le classement peut varier en changeant les paliers. Les réponses HAL de Spring Data REST incluent des représentations et liens supplémentaires. Le benchmark n’isole pas le coût de HAL du reste de la pile. Pour un CRUD exposé rapidement, Spring Data REST réduit le code des contrôleurs. Pour adapter la représentation ou la logique des routes, Jersey et Spring MVC permettent un contrôle direct.
