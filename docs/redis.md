# Infrastructure événementielle — Redis Streams

## 1. Objectif

Dans le cadre du projet Préventio, Redis Streams permet
de mettre en place une communication asynchrone entre
les microservices Rappels et Stats.

Cette architecture vise à :

- Découpler les microservices.
- Assurer la conservation des événements.
- Permettre leur consommation asynchrone.
- Confirmer leur traitement par acquittement.
- Récupérer les événements non acquittés.
- Limiter les données échangées au strict nécessaire.

## 2. Architecture cible

```mermaid
flowchart LR
    R[Rappels - Producteur]
    E[Redis Streams]
    S[Stats - Consommateur]
    V[(Volume Docker)]
    P[(PostgreSQL - Prévu)]

    R -->|XADD| E
    E -->|XREADGROUP| S
    S -->|XACK| E
    E --- V
    S -.-> P
```

Redis constitue le middleware événementiel.

Le microservice Rappels publiera un événement après
la génération réussie d'un rappel.

Le microservice Stats consommera cet événement afin
de produire des statistiques techniques agrégées.

À ce stade, les échanges sont simulés avec redis-cli.
L'intégration Java et PostgreSQL reste à réaliser.

## 3. Technologies et configuration

| Composant | Configuration |
|---|---|
| Redis | 7.4.12 Alpine |
| Image | Docker Hub officielle |
| Versionnement | Tag et digest SHA-256 |
| Orchestration locale | Docker Compose |
| Communication | Redis Streams |
| Port local | 127.0.0.1:6379 |
| Persistance | AOF |
| Synchronisation AOF | everysec |
| Volume | preventio_redis-data |
| Réseau | preventio_preventio-network |
| Mémoire Redis maximale | 128 Mio |
| Mémoire du conteneur | 256 Mio |
| CPU maximal | 0,5 CPU |
| Politique mémoire | noeviction |
| Healthcheck | redis-cli ping |

L'image Docker est épinglée par digest afin de garantir
la reproductibilité du déploiement.

Le manifeste de l'image prend en charge les architectures
AMD64, ARM64 et plusieurs autres architectures.

L'exécution a été validée sur AMD64.

## 4. Prérequis

- Git.
- Docker Desktop ou Docker Engine.
- Docker Compose V2.
- Un terminal PowerShell pour les commandes suivantes.
- Un port local 6379 disponible.

## 5. Installation

Depuis la racine du dépôt :

```powershell
docker compose config --quiet
docker compose up -d --wait --wait-timeout 120
docker compose ps
```

Vérifier la disponibilité de Redis :

```powershell
docker compose exec -T redis redis-cli PING
```

Résultat attendu :

```text
PONG
```

Consulter les journaux :

```powershell
docker compose logs --tail 50 redis
```

## 6. Contrat événementiel proposé

### Événement REMINDER_CREATED

Cet événement représente la génération réussie
d'un rappel par le microservice Rappels.

Exemple :

```json
{
  "event_id": "05b4b62b-ba44-4c93-baea-a1910bef4421",
  "event_type": "REMINDER_CREATED",
  "source": "rappels",
  "timestamp": "2026-12-09T17:18:22Z",
  "schema_version": "1"
}
```

| Champ | Description |
|---|---|
| event_id | Identifiant unique de l'événement, UUID |
| event_type | Type d'événement |
| source | Microservice producteur |
| timestamp | Date de création en UTC |
| schema_version | Version du contrat événementiel |

L'identifiant event_id permettra de mettre en place
une stratégie d'idempotence dans le consommateur.

Le contrat devra être validé par les deux membres
du projet avant son intégration définitive.

## 7. Protection des données

Les événements ne doivent contenir aucune information
permettant d'identifier directement un utilisateur.

Les informations suivantes sont exclues :

- Nom et prénom.
- Adresse électronique.
- Adresse postale.
- Âge et sexe.
- Identifiant patient.
- Type de dépistage individuel.
- Date médicale individuelle.
- Résultat médical.

Le service Stats a pour objectif de produire des
statistiques techniques agrégées.

## 8. Tests fonctionnels

Les tests utilisent un Stream dédié afin de ne pas
mélanger les événements de test et les futurs
événements applicatifs.

Les commandes suivantes supposent un Stream de test
initialement absent.

### 8.1. Initialisation

```powershell
$stream = "preventio:test:" + [guid]::NewGuid().ToString()
$group = "stats-group"
$consumer1 = "stats-consumer-1"
$consumer2 = "stats-consumer-2"
```

### 8.2. Publication

```powershell
$eventId = [guid]::NewGuid().ToString()
$timestamp = [DateTime]::UtcNow.ToString("yyyy-MM-ddTHH:mm:ssZ")

$messageId = docker compose exec -T redis redis-cli -e --raw XADD $stream "*" event_id $eventId event_type REMINDER_CREATED source rappels timestamp $timestamp schema_version 1

$messageId
```

### 8.3. Vérification du Stream

```powershell
docker compose exec -T redis redis-cli TYPE $stream
docker compose exec -T redis redis-cli XLEN $stream
docker compose exec -T redis redis-cli XRANGE $stream - "+"
docker compose exec -T redis redis-cli XINFO STREAM $stream
```

Résultats attendus :

- Type : stream.
- Nombre d'événements : 1.
- Présence des cinq champs du contrat.

### 8.4. Création du groupe de consommateurs

```powershell
docker compose exec -T redis redis-cli -e XGROUP CREATE $stream $group 0 MKSTREAM

docker compose exec -T redis redis-cli XINFO GROUPS $stream
```

Le groupe est initialisé à 0 afin de pouvoir consommer
les événements déjà présents dans le Stream.

### 8.5. Consommation

```powershell
docker compose exec -T redis redis-cli -e XREADGROUP GROUP $group $consumer1 COUNT 1 STREAMS $stream ">"

docker compose exec -T redis redis-cli XPENDING $stream $group
```

Résultat attendu : un événement en attente
d'acquittement.

### 8.6. Acquittement

Après vérification de l'identifiant reçu :

```powershell
docker compose exec -T redis redis-cli -e XACK $stream $group $messageId

docker compose exec -T redis redis-cli XPENDING $stream $group

docker compose exec -T redis redis-cli XLEN $stream
```

Résultats attendus :

- XACK : 1.
- Pending : 0.
- XLEN : 1.

L'acquittement ne supprime pas l'événement du Stream.

Dans l'application finale, l'acquittement devra être
effectué uniquement après la réussite du traitement
métier.

## 9. Test de persistance

Ce test vérifie la conservation des événements et
de l'état du groupe après remplacement du conteneur.

À effectuer uniquement dans l'environnement local.

```powershell
$oldContainerId = docker compose ps -q redis

docker compose down

docker volume ls

docker compose up -d --wait --wait-timeout 120

$newContainerId = docker compose ps -q redis

$oldContainerId -ne $newContainerId
```

Vérification des données :

```powershell
docker compose exec -T redis redis-cli XLEN $stream

docker compose exec -T redis redis-cli XRANGE $stream - "+"

docker compose exec -T redis redis-cli XINFO GROUPS $stream

docker compose exec -T redis redis-cli XPENDING $stream $group

docker compose logs --tail 50 redis
```

Résultats attendus :

- Identifiant du conteneur différent.
- Volume Docker conservé.
- Événement conservé.
- Groupe de consommateurs conservé.
- État d'acquittement conservé.

Ne pas utiliser docker compose down -v pendant ce test,
car cette commande supprimerait le volume persistant.

## 10. Test de reprise après interruption

### 10.1. Publication d'un deuxième événement

```powershell
$eventId2 = [guid]::NewGuid().ToString()
$timestamp2 = [DateTime]::UtcNow.ToString("yyyy-MM-ddTHH:mm:ssZ")

$messageId2 = docker compose exec -T redis redis-cli -e --raw XADD $stream "*" event_id $eventId2 event_type REMINDER_CREATED source rappels timestamp $timestamp2 schema_version 1
```

### 10.2. Simulation d'une interruption

```powershell
docker compose exec -T redis redis-cli -e XREADGROUP GROUP $group $consumer1 COUNT 1 STREAMS $stream ">"

docker compose exec -T redis redis-cli XPENDING $stream $group - "+" 10
```

Le premier consommateur reçoit l'événement sans
l'acquitter, afin de simuler une interruption.

### 10.3. Récupération par un deuxième consommateur

```powershell
Start-Sleep -Seconds 6

docker compose exec -T redis redis-cli -e XAUTOCLAIM $stream $group $consumer2 5000 0-0 COUNT 10

docker compose exec -T redis redis-cli XPENDING $stream $group - "+" 10

docker compose exec -T redis redis-cli XINFO CONSUMERS $stream $group
```

Le deuxième consommateur récupère l'événement
non acquitté.

Le délai de 5 secondes est réservé au test local.
Il devra être adapté aux durées de traitement
de l'application.

### 10.4. Acquittement final

Après vérification de l'identifiant récupéré :

```powershell
docker compose exec -T redis redis-cli -e XACK $stream $group $messageId2

docker compose exec -T redis redis-cli XPENDING $stream $group

docker compose exec -T redis redis-cli XINFO GROUPS $stream

docker compose exec -T redis redis-cli XLEN $stream
```

Résultats attendus :

- Deux événements conservés.
- Deux consommateurs.
- Aucun événement en attente.
- Aucun événement restant à distribuer.

## 11. Résultats des tests du 9 décembre 2026

Environnement : Windows, Docker Desktop, Linux AMD64.

| Indicateur | Résultat observé |
|---|---|
| Version Redis | 7.4.12 |
| Taille de l'image locale | 58 Mo |
| Premier démarrage Compose | 9,3 secondes |
| Recréation du conteneur | 7 secondes |
| Rechargement AOF | 5 millisecondes |
| Mémoire observée au repos | 8,297 Mio |
| CPU observé au repos | 1,15 % |
| Utilisateur Redis | UID 999 |
| Publication | Réussie |
| Consommation | Réussie |
| Acquittement | Réussi |
| Persistance après recréation | Réussie |
| Récupération XAUTOCLAIM | Réussie |
| Événements conservés en fin de test | 2 |
| Consommateurs | 2 |
| Pending final | 0 |
| Lag final | 0 |

Les mesures CPU et mémoire correspondent à une
observation ponctuelle au repos.

Elles ne constituent pas un test de charge.

Les tests ont été réalisés sur le Stream
preventio:test:events.

## 12. Sécurité

Mesures mises en place :

- Image officielle versionnée et épinglée par digest.
- Publication du port uniquement sur localhost.
- Processus Redis exécuté avec un utilisateur non-root.
- Option no-new-privileges.
- Limitation des ressources CPU et mémoire.
- Réseau Docker dédié.
- Minimisation des données événementielles.
- Healthcheck.

Le réseau Docker dédié ne constitue pas à lui seul
une isolation réseau complète.

Cette configuration est destinée au développement
local et ne doit pas être exposée publiquement.

## 13. Limites et améliorations prévues

- Authentification Redis et ACL.
- Chiffrement TLS.
- Analyse des vulnérabilités de l'image.
- Gestion sécurisée des secrets.
- Politique de rétention des événements.
- Gestion des erreurs de publication.
- Gestion des événements invalides.
- Idempotence du consommateur.
- Tests automatisés.
- Tests de charge.
- Supervision des événements non acquittés.
- Sauvegarde et restauration.
- Haute disponibilité.
- Déploiement Kubernetes.

Redis Streams permet une stratégie de traitement
avec redélivrance des événements non acquittés.

Il ne garantit pas à lui seul un traitement métier
exactement une fois.

La configuration AOF everysec peut entraîner une
perte des écritures récentes lors d'une panne brutale.

La politique noeviction peut provoquer un refus
des nouvelles écritures lorsque la limite mémoire
est atteinte.

Le test de persistance effectué concerne une
recréation normale du conteneur.

## 14. Nettoyage des événements de test

Après validation des résultats, il est possible
de supprimer uniquement le Stream créé pour le test.

Vérifier préalablement sa valeur :

```powershell
$stream
```

Puis, uniquement s'il s'agit bien du Stream de test :

```powershell
if ($stream -like "preventio:test:*") {
    docker compose exec -T redis redis-cli DEL $stream
}
```

Ne jamais utiliser FLUSHALL pour nettoyer
un environnement partagé.

## 15. Arrêt de l'environnement

```powershell
docker compose stop
```

Pour supprimer les conteneurs et le réseau tout
en conservant les volumes :

```powershell
docker compose down
```

## 16. Prochaines étapes

1. Développer le microservice Stats en Java.
2. Intégrer Spring Data Redis.
3. Implémenter le consommateur événementiel.
4. Intégrer le producteur dans Rappels.
5. Implémenter l'idempotence.
6. Ajouter les tests unitaires et d'intégration.
7. Dockeriser le microservice Stats.
8. Déployer l'architecture dans Kubernetes.
9. Intégrer les contrôles DevSecOps.

## 17. Contribution

Configuration de Redis, documentation et validation
technique :

Séfora CAPRICORNE

Projet Préventio — MIAGE
Programmation distribuée, Cloud et DevOps.