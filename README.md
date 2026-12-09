
# Préventio

Projet de microservices (Java / Spring Boot, Docker, Kubernetes) autour de la prévention santé :
quels dépistages pour quel profil, avec rappels et recherche de centres.

## 1. Objectifs du projet

- Identifier les dépistages recommandés selon un profil.
- Calculer la date du prochain dépistage.
- Générer un rappel au format calendrier ICS.
- Rechercher des centres de dépistage.
- Produire des statistiques techniques d'utilisation.
- Mettre en œuvre une architecture distribuée, événementielle et sécurisée.

Projet universitaire MIAGE — Programmation distribuée, Cloud et DevOps.

## 2. Services

| Service | Rôle | Port applicatif | État |
|---|---|---|---|
| `eligibilite` | Donne les dépistages recommandés selon l'âge et le sexe | 8080 | Fonctionnel |
| `rappels` | Calcule la date du prochain dépistage (appelle `eligibilite`) et génère un calendrier ICS | 8081 | Fonctionnel |
| `stats` | Consomme les événements et produit des statistiques techniques | 8082 | À développer |
| `centres` | Recherche de centres de dépistage (données CeGIDD notamment) | 8083 | À développer |
| `gateway` | Point d'entrée HTTP via Kubernetes Ingress | 8088 en port-forward local | Fonctionnel |

Les ports des futurs services sont prévisionnels.

## 3. Architecture actuelle

```mermaid
flowchart TD
    Client[Client HTTP] --> Gateway[NGINX Ingress]
    Gateway --> E[Service eligibilite]
    Gateway --> R[Service rappels]
    R -->|REST| E
```

La communication entre les services repose actuellement sur HTTP REST.

Dans Kubernetes, le service `rappels` communique avec `eligibilite` via le DNS interne du cluster.

## 4. Architecture événementielle prévue

```mermaid
flowchart TD
    Client[Client HTTP] --> Gateway[Gateway]
    Gateway --> E[Eligibilite]
    Gateway --> R[Rappels]
    Gateway -.-> C[Centres]
    R -->|REST| E
    R -.->|REMINDER_CREATED| Redis[Redis Streams]
    Redis -.->|Consommation des événements| S[Stats]
    S -.-> DB[(PostgreSQL)]
```

Les composants et communications en pointillés sont prévisionnels.

Redis Streams est la solution proposée pour la communication asynchrone entre les microservices.

Le service Stats devra traiter des événements techniques sans collecter de données personnelles de santé.

## 5. Technologies

### Technologies actuellement utilisées

- Java 17
- Spring Boot 3.3.5
- Maven
- API REST
- JSON
- Docker
- Docker Hub
- Kubernetes
- Minikube
- NGINX Ingress
- Git et GitHub

### Technologies prévues

- Redis Streams
- Spring Data Redis
- PostgreSQL
- gRPC
- React
- JUnit
- GitHub Actions
- Outils de sécurité DevSecOps
- Déploiement Cloud

## 6. Structure du dépôt

```text
DevOps-Projet/
├── eligibilite/
│   ├── src/
│   ├── k8s/
│   ├── Dockerfile
│   └── pom.xml
├── rappels/
│   ├── src/
│   ├── k8s/
│   ├── Dockerfile
│   └── pom.xml
├── gateway/
│   └── k8s/
│       └── ingress.yaml
├── .gitignore
└── README.md
```

Les répertoires `stats` et `centres` seront ajoutés progressivement.

## 7. Prérequis

- Git
- JDK 17 ou compatible
- Maven
- Docker Desktop ou Docker Engine
- Minikube
- kubectl compatible avec la version du cluster

Vérification sous PowerShell :

```powershell
git --version
java -version
mvn -version
docker version
minikube version
minikube kubectl -- version
```

## 8. Lancer un service en local

### Éligibilité

```powershell
cd eligibilite
mvn spring-boot:run
```

Tester :

```powershell
curl.exe -i "http://localhost:8080/health"
curl.exe -i "http://localhost:8080/depistages?age=52&sexe=F"
```

### Rappels

Depuis la racine du dépôt, dans un autre terminal :

```powershell
cd rappels
$env:ELIGIBILITE_URL = "http://localhost:8080"
mvn spring-boot:run
```

Tester :

```powershell
curl.exe -i "http://localhost:8081/health"
```

Le service Éligibilité doit être disponible pour permettre la génération des rappels.

## 9. Images Docker

Images actuellement publiées sur Docker Hub :

```powershell
docker pull marinatien/eligibilite:1.0
docker pull marinatien/rappels:1.0
```

### Exécution locale des deux services

```powershell
docker network create preventio-test

docker run -d --name eligibilite-test --network preventio-test -p 127.0.0.1:8080:8080 marinatien/eligibilite:1.0

docker run -d --name rappels-test --network preventio-test -e ELIGIBILITE_URL=http://eligibilite-test:8080 -p 127.0.0.1:8081:8081 marinatien/rappels:1.0
```

Attendre le démarrage des applications avant de tester les API.

```powershell
docker ps
docker logs eligibilite-test
docker logs rappels-test
```

### Nettoyage de l'environnement de test

```powershell
docker stop rappels-test eligibilite-test
docker rm rappels-test eligibilite-test
docker network rm preventio-test
```

### Construction et publication d'une nouvelle image

Exemple avec le service Éligibilité, depuis la racine du dépôt :

```powershell
$dockerHubUser = "VOTRE_COMPTE_DOCKERHUB"

docker build -t "${dockerHubUser}/eligibilite:1.0" eligibilite
docker push "${dockerHubUser}/eligibilite:1.0"
```

Adapter ensuite la référence de l'image dans le manifest Kubernetes si nécessaire.

Ne pas écraser une version publiée par un autre membre du projet sans coordination préalable.

## 10. Déploiement Kubernetes

Depuis la racine du dépôt :

```powershell
minikube start --driver=docker
minikube status
minikube kubectl -- get nodes
```

Validation préalable des manifests :

```powershell
minikube kubectl -- apply --dry-run=server -f eligibilite/k8s/
minikube kubectl -- apply --dry-run=server -f rappels/k8s/
```

Déploiement :

```powershell
minikube kubectl -- apply -f eligibilite/k8s/
minikube kubectl -- rollout status deployment/eligibilite --timeout=300s

minikube kubectl -- apply -f rappels/k8s/
minikube kubectl -- rollout status deployment/rappels --timeout=300s
```

Vérification :

```powershell
minikube kubectl -- get pods -o wide
minikube kubectl -- get deployments
minikube kubectl -- get services
minikube kubectl -- get endpointslices
```

## 11. Configuration de la Gateway

```powershell
minikube addons enable ingress

minikube kubectl -- rollout status deployment/ingress-nginx-controller -n ingress-nginx --timeout=300s

minikube kubectl -- apply -f gateway/k8s/

minikube kubectl -- get ingress
```

Dans un terminal dédié :

```powershell
minikube kubectl -- port-forward -n ingress-nginx service/ingress-nginx-controller 8088:80
```

Point d'entrée local :

http://127.0.0.1:8088

Le port-forward doit rester actif pendant les tests.

## 12. Tests fonctionnels

### Éligibilité

```powershell
curl.exe -i "http://127.0.0.1:8088/depistages?age=52&sexe=F"
```

Résultat attendu : HTTP 200.

### Rappels

```powershell
$body = @{
    depistage_id = "mammographie"
    date_dernier = "2026-10-15"
} | ConvertTo-Json

$response = Invoke-WebRequest -UseBasicParsing `
    -Method Post `
    -Uri "http://127.0.0.1:8088/rappels" `
    -ContentType "application/json" `
    -Body $body

$json = [System.Text.Encoding]::UTF8.GetString(
    $response.RawContentStream.ToArray()
)

$result = $json | ConvertFrom-Json

$response.StatusCode
$result.date_prochain
$result.ics
```

Résultats attendus pour ce scénario de test :

- HTTP 200
- Date du prochain dépistage : 2028-10-15
- Contenu calendrier ICS généré

### Test négatif

```powershell
curl.exe -i "http://127.0.0.1:8088/route-inexistante"
```

Résultat attendu : HTTP 404.

## 13. Résultats de validation

Validation réalisée le 9 décembre 2026 sur un deuxième environnement Windows.

| Test | Résultat |
|---|---|
| Téléchargement des images Docker Hub | Réussi |
| Exécution locale des deux conteneurs | Réussi |
| Communication REST interservices | Réussi |
| Déploiement Kubernetes | Réussi |
| Routage via Ingress | Réussi |
| GET /depistages | HTTP 200 |
| POST /rappels | HTTP 200 |
| Génération du contenu ICS | Réussi |
| Encodage UTF-8 | Réussi |
| Route inexistante | HTTP 404 |
| Test séquentiel de disponibilité | 20/20 HTTP 200 |

### Mesures observées

- Nombre de requêtes : 20
- Taux de réussite observé : 100 %
- Temps de réponse minimal : 26,46 ms
- Temps de réponse maximal : 804,92 ms
- Requêtes traitées en moins de 100 ms : 85 %

Ces résultats correspondent à un test local séquentiel d'environ une minute. Ils ne constituent pas un test de charge ni une garantie de disponibilité à long terme.

## 14. Collaboration Git

Le développement s'effectue sur des branches dédiées.

```powershell
git status
git switch main
git pull --ff-only origin main
git switch -c feature/nom-fonctionnalite
```

Après modification et validation :

```powershell
git status
git diff
git add CHEMIN_DU_FICHIER
git diff --cached
git commit -m "feat: description de la fonctionnalite"
git push -u origin HEAD
```

Créer ensuite une Pull Request sur GitHub pour permettre la relecture par le binôme avant fusion.

### Conventions de commits

| Préfixe | Usage |
|---|---|
| feat | Nouvelle fonctionnalité |
| fix | Correction |
| docs | Documentation |
| test | Tests |
| refactor | Restructuration du code |
| build | Construction et dépendances |
| ci | Intégration continue |
| chore | Maintenance |

## 15. Sécurité et améliorations techniques

Travaux restant à réaliser :

- [ ] Exécuter les conteneurs avec un utilisateur non-root.
- [ ] Analyser les vulnérabilités des images et dépendances.
- [ ] Ajouter des startup probes et liveness probes adaptées.
- [ ] Définir les ressources CPU et mémoire.
- [ ] Limiter l'exposition réseau des services internes.
- [ ] Configurer les timeouts des communications interservices.
- [ ] Mettre en place une gestion sécurisée des secrets.
- [ ] Vérifier la compatibilité des images AMD64 et ARM64.
- [ ] Mettre en place des tests automatisés.
- [ ] Tester la persistance des données.
- [ ] Diagnostiquer les redémarrages du Storage Provisioner.
- [ ] Étudier une solution Gateway maintenue pour la cible finale.
- [ ] Mettre en place une chaîne CI/CD.
- [ ] Sécuriser les communications.

## 16. Feuille de route

- [x] Service Éligibilité.
- [x] Service Rappels.
- [x] Publication des premières images Docker.
- [x] Déploiement Kubernetes.
- [x] Gateway Ingress.
- [x] Validation fonctionnelle sur un deuxième ordinateur.
- [ ] Installation de Redis.
- [ ] Architecture événementielle.
- [ ] Service Stats.
- [ ] Service Centres.
- [ ] Persistance PostgreSQL.
- [ ] Communication gRPC.
- [ ] Interface utilisateur.
- [ ] Industrialisation DevSecOps.
- [ ] Déploiement Cloud.
- [ ] Rapport et soutenance.

## 17. Confidentialité et limites

Préventio est un projet universitaire de prévention santé.

L'application ne constitue pas un dispositif de diagnostic médical.

Les règles de dépistage doivent être vérifiées et actualisées à partir de sources médicales de référence.

L'architecture cible vise à éviter le stockage de données personnelles de santé.

## 18. Contributeurs

- Marina TIEN
- Séfora CAPRICORNE