# Lab 13 — Comparer les performances de trois implémentations REST

Ce guide reformule l’étude du cours Architecture Microservices. Les tableaux sont à compléter après les mesures. [Énoncé sur MLIAEdu](https://mliaedu.toubkalit.com/student/courses/7/labs/204)

## Définir une API commune aux trois variantes

Utiliser le même modèle JPA, les mêmes routes, le même peuplement et les mêmes paramètres de pagination pour chaque variante. L’étude compare le coût des choix d’implémentation lorsque la charge, la base et la machine restent comparables.

| Variante | Pile à tester | Exposition de l’API |
| --- | --- | --- |
| A | JAX-RS avec Jersey et JPA/Hibernate | Ressources déclarées à la main |
| C | Spring Boot, Spring MVC et `@RestController` | Contrôleurs déclarés à la main |
| D | Spring Boot et Spring Data REST | Repositories exposés automatiquement |

![Illustration des variantes fournie dans l’énoncé](assets/images/001.png)

### Modèle et données d’essai

Une catégorie possède un code unique et plusieurs articles. Chaque article a un SKU unique, un nom, un prix, un stock et une catégorie obligatoire. Générer 2 000 catégories et 100 000 articles, soit environ 50 articles par catégorie. Préparer des corps de requête de 1 Ko avec nom, prix et stock. Pour les essais à 5 Ko, inclure une description textuelle simulée dans le corps. Le DDL de référence ci-dessous vise PostgreSQL. Une adaptation à MySQL demande d’ajuster les types.

```pgsql
CREATE TABLE category (
   id BIGSERIAL PRIMARY KEY,
   code VARCHAR(32) UNIQUE NOT NULL,
   name VARCHAR(128) NOT NULL,
   updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE TABLE item (
   id BIGSERIAL PRIMARY KEY,
   sku VARCHAR(64) UNIQUE NOT NULL,
   name VARCHAR(128) NOT NULL,
   price NUMERIC(10,2) NOT NULL,
   stock INT NOT NULL,
   category_id BIGINT NOT NULL REFERENCES category(id),
   updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_item_category ON item(category_id);
CREATE INDEX idx_item_updated_at ON item(updated_at);
```

Côté JPA, déclarer la catégorie de l’article avec `@ManyToOne(fetch = LAZY)` et la collection inverse avec `@OneToMany(mappedBy = "category")`. Pour paginer, utiliser `findAll(Pageable)` puis `findByCategoryId(Long, Pageable)` pour le filtre. Comparer le comportement d’un `join fetch` sur `i.category` si les accès déclenchent un problème N+1. Spring Data REST expose `ItemRepository` et `CategoryRepository` et leurs relations. On peut utiliser des projections pour ajuster le volume HAL comparé.

### Contrat à reproduire

| Ressource ou relation | Routes |
| --- | --- |
| Catégories | `GET /categories?page=&size=`, `GET /categories/{id}`, `POST /categories`, `PUT /categories/{id}`, `DELETE /categories/{id}` |
| Articles | `GET /items?page=&size=`, `GET /items/{id}`, `POST /items`, `PUT /items/{id}`, `DELETE /items/{id}` |
| Filtre par catégorie | `GET /items?categoryId=…&page=&size=` |
| Recherche des articles d’une catégorie | `GET /categories/{id}/items`, avec pagination dans le scénario de lecture |

## Organiser les campagnes JMeter

L’environnement proposé associe Java 21, PostgreSQL 14+, Spring Boot 3.x ou Jersey et Jackson. Ubuntu 22.04, Windows et macOS figurent dans la fiche. Utiliser JMeter pour la charge, InfluxDB v2 pour les résultats et Prometheus avec Grafana pour les métriques JVM et leur affichage.

**T1 — Charge à appliquer à chaque variante**

| Plan | Répartition des requêtes | Threads | Montée en charge | Durée par palier |
| --- | --- | --- | --- | --- |
| READ-heavy | 50 % liste des articles (50 par page), 20 % articles filtrés, 20 % articles d’une catégorie, 10 % liste des catégories | 50, 100, 200 | 60 s | 10 min |
| JOIN-filter | 70 % articles filtrés par catégorie, 30 % recherche d’un article par ID | 60, 120 | 60 s | 8 min |
| MIXED | 40 % lecture paginée des articles, 20 % création d’articles, 10 % mise à jour d’articles, 10 % suppression d’articles, 10 % création de catégories et 10 % mise à jour de catégories | 50, 100 | 60 s | 10 min |
| HEAVY-body | 50 % création d’articles, 50 % mise à jour d’articles | 30, 60 | 60 s | 8 min |

Dans MIXED, les créations et mises à jour d’articles emploient 1 Ko et les créations de catégories 0,5 à 1 Ko. Dans HEAVY-body, chaque `POST` ou `PUT` envoie 5 Ko.

Paramétrer les identifiants existants et les corps via CSV Data Set Config. Indiquer l’adresse de la variante dans HTTP Request Defaults. Relier le Backend Listener à InfluxDB (organisation `perf`, bucket `jmeter`). Garder les listeners lourds désactivés pendant les mesures et lancer une variante à la fois.

## Renseigner les résultats

**T0 — Environnement des mesures**

| À relever | Valeur |
| --- | --- |
| Modèle CPU, nombre de cœurs et RAM | |
| Système d’exploitation et noyau | |
| Version Java, options Xms/Xmx et GC | |
| Versions Docker et Compose, si utilisés | |
| Versions PostgreSQL et JMeter | |
| Versions Prometheus, Grafana et InfluxDB | |
| HikariCP, minimum, maximum et délai d’attente | |

**T2 — Résultats JMeter par variante et scénario**

| Scénario | Variante | Débit (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Erreurs (%) |
| --- | --- | --- | --- | --- | --- | --- |
| READ-heavy | A |  |  |  |  |  |
| READ-heavy | C |  |  |  |  |  |
| READ-heavy | D |  |  |  |  |  |
| JOIN-filter | A |  |  |  |  |  |
| JOIN-filter | C |  |  |  |  |  |
| JOIN-filter | D |  |  |  |  |  |
| MIXED | A |  |  |  |  |  |
| MIXED | C |  |  |  |  |  |
| MIXED | D |  |  |  |  |  |
| HEAVY-body | A |  |  |  |  |  |
| HEAVY-body | C |  |  |  |  |  |
| HEAVY-body | D |  |  |  |  |  |

**T3 — Mesures Prometheus sur la JVM**

| Variante | CPU moyen/pic (%) | Tas moyen/pic (Mo) | GC moyen/pic (ms/s) | Threads actifs moyens/pic | Connexions Hikari actives/max |
| --- | --- | --- | --- | --- | --- |
| A | | | | | |
| C | | | | | |
| D | | | | | |

**T4 — Détail des routes dans JOIN-filter**

| Route | Variante | Débit (req/s) | p95 (ms) | Erreurs (%) | Observations |
| --- | --- | --- | --- | --- | --- |
| GET /items?categoryId=… | A |  |  |  |  |
| GET /items?categoryId=… | C |  |  |  |  |
| GET /items?categoryId=… | D |  |  |  |  |
| GET /categories/{id}/items | A |  |  |  |  |
| GET /categories/{id}/items | C |  |  |  |  |
| GET /categories/{id}/items | D |  |  |  |  |

**T5 — Détail des routes dans MIXED**

| Route | Variante | Débit (req/s) | p95 (ms) | Erreurs (%) | Observations |
| --- | --- | --- | --- | --- | --- |
| GET /items | A |  |  |  |  |
| GET /items | C |  |  |  |  |
| GET /items | D |  |  |  |  |
| POST /items | A |  |  |  |  |
| POST /items | C |  |  |  |  |
| POST /items | D |  |  |  |  |
| PUT /items/{id} | A |  |  |  |  |
| PUT /items/{id} | C |  |  |  |  |
| PUT /items/{id} | D |  |  |  |  |
| DELETE /items/{id} | A |  |  |  |  |
| DELETE /items/{id} | C |  |  |  |  |
| DELETE /items/{id} | D |  |  |  |  |
| GET /categories | A |  |  |  |  |
| GET /categories | C |  |  |  |  |
| GET /categories | D |  |  |  |  |
| POST /categories | A |  |  |  |  |
| POST /categories | C |  |  |  |  |
| POST /categories | D |  |  |  |  |

**T6 — Incidents relevés pendant les essais**

| Exécution | Variante | Erreur HTTP, base ou timeout | Fréquence (%) | Cause à vérifier | Correction |
| --- | --- | --- | --- | --- | --- |
| | | | | | |
| | | | | | |

**T7 — Comparaison finale**

| Critère | Variante retenue | Écart mesuré | Interprétation |
| --- | --- | --- | --- |
| Débit global | | | |
| Latence p95 | | | |
| Stabilité et erreurs | | | |
| Empreinte CPU et mémoire | | | |
| Facilité à exposer les relations | | | |

## Préparer la remise

Rassembler le code des variantes A, C et D, les plans JMeter `.jmx` des quatre scénarios et les CSV d’identifiants ou de données. Ajouter les tableaux de bord Grafana (JMeter et JVM), les exports CSV, les captures et les tableaux T0 à T7 remplis. Discuter l’effet des jointures, de la pagination et de HAL. Appuyer les recommandations avec les chiffres, en distinguant les lectures relationnelles, les écritures fréquentes et la mise en place rapide d’un CRUD.
