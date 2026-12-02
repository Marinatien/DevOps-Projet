# Préventio

Projet de microservices (Java / Spring Boot, Docker, Kubernetes) autour de la prévention santé :
quels dépistages pour quel profil, avec rappels et recherche de centres.

## Services

| Service | Rôle | Port | État |
|---|---|---|---|
| `eligibilite` | donne les dépistages recommandés selon l'âge et le sexe | 8080 | étape 1 |
| `rappels` | calcule la date du prochain dépistage (appelle `eligibilite`) | 8081 | étape 2 |
| `centres` | recherche de centres de dépistage (données CeGIDD) | - | à faire |

## Lancer un service en local

```bash
cd eligibilite
mvn spring-boot:run
# puis : http://localhost:8080/depistages?age=52&sexe=F
```

## Docker et Kubernetes (exemple avec eligibilite)

```bash
docker build -t <user-dockerhub>/eligibilite:1.0 eligibilite
docker push <user-dockerhub>/eligibilite:1.0
kubectl apply -f eligibilite/k8s/
minikube service eligibilite --url
```

Dans `eligibilite/k8s/deployment.yaml`, remplacer `TON_USER_DOCKERHUB` par le compte Docker Hub utilisé par le binôme.
