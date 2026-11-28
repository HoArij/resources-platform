# Resources Platform

Plateforme de microservices pour la gestion des ressources d'un projet
(ressources humaines et matérielles, compétences, disponibilités, allocations).

**Stack** : Spring Boot 3.5, Spring Cloud 2025.0, Apache Kafka, Firebase Firestore, Maven.

## Architecture

| Module | Rôle |
|---|---|
| common-lib | Événements Kafka, exceptions, constantes partagées |
| config-server | Configuration centralisée (fichiers dans `src/main/resources/configs`) |
| discovery-server | Annuaire des services (Eureka) |
| api-gateway | Point d'entrée unique, routage vers les services |
| resource-service | Référentiel des ressources, compétences, disponibilités, matériel |
| allocation-service | Affectations, capacité, sur-allocation |
| reporting-service | Rapports et tableaux de bord |
| notification-service | Alertes (consomme les événements Kafka) |

## Ports

| Service | Port |
|---|---|
| api-gateway | **9080** |
| resource-service | 8081 |
| allocation-service | 8082 |
| reporting-service | 8083 |
| notification-service | 8084 |
| config-server | 8888 |
| discovery-server (Eureka) | 8761 |
| Kafka | 9092 |
| Firestore emulator | **8089** |
| Emulator UI | 4000 |

> Si un de ces ports est déjà utilisé sur votre machine, vérifiez avec
> `netstat -ano | findstr :<port>`. Le port de la gateway se change dans
> `config-server/src/main/resources/configs/api-gateway.yml`.

## Prérequis

- JDK 21 (pour le projet) et Maven (ou celui d'IntelliJ)
- Git
- Node.js + Firebase CLI : `npm i -g firebase-tools`
- Apache Kafka 4.x installé dans `C:\kafka` (chemin court, sans espaces)
- JDK 17+ pour Kafka, JDK 21+ pour l'émulateur Firestore

## Installation

```powershell
git clone https://github.com/<user>/resources-platform.git
cd resources-platform
```

Puis dans IntelliJ : ouvrir le projet, *Maven → Reload All Projects*,
et lancer `clean` puis `install` (avec *Skip Tests*).

## Variables d'environnement

Voir `.env.example`. À définir dans la configuration d'exécution IntelliJ de
`ResourceServiceApplication` (*Run → Edit Configurations → Environment variables*) :

```
FIRESTORE_EMULATOR_HOST=127.0.0.1:8089;FIREBASE_PROJECT_ID=resources-platform-dev;KAFKA_BOOTSTRAP=127.0.0.1:9092
```

**Ne jamais commiter** une clé Firebase (`*-adminsdk-*.json`). Elle se partage par un canal privé.

## Ordre de lancement

1. **Kafka** (fenêtre PowerShell dédiée)

```powershell
$env:JAVA_HOME = "C:\java\jdk-17.0.2"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
cd C:\kafka
java -Xmx1G -Xms1G "-Dkafka.logs.dir=C:\kafka\logs" -cp "C:\kafka\libs\*" kafka.Kafka C:\kafka\config\server.properties
```

(Le formatage du stockage `kafka-storage format` ne se fait qu'une seule fois.)

2. **Émulateur Firestore** (fenêtre PowerShell dédiée, Java 21+)

```powershell
$env:JAVA_HOME = "<chemin du JDK 21 ou plus>"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
cd <dossier du projet>
firebase emulators:start --only firestore
```

3. `ConfigServerApplication`
4. `DiscoveryServerApplication`
5. `ResourceServiceApplication` (puis allocation, reporting, notification)
6. `ApiGatewayApplication`

## Vérifications

| Test | URL | Résultat attendu |
|---|---|---|
| Config Server | http://localhost:8888/resource-service/default | JSON avec `server.port: 8081` |
| Eureka | http://localhost:8761 | Services listés en UP |
| Firestore | http://localhost:9080/api/resources/ping-db | `{"message":"hello",...}` |
| Kafka | http://localhost:9080/api/resources/ping-kafka | `{"status":"sent"}` |
| Emulator UI | http://127.0.0.1:4000/firestore | Collection `ping` |

Lire les messages Kafka (fenêtre PowerShell dédiée) :

```powershell
cd C:\kafka
java -cp "C:\kafka\libs\*" org.apache.kafka.tools.consumer.ConsoleConsumer --topic resource.events --from-beginning --bootstrap-server 127.0.0.1:9092
```

## Workflow Git

- `main` : version stable (démo)
- `develop` : intégration
- `feature/<service>-<sujet>` : une branche par tâche (ex. `feature/resource-crud`)
- Commits : `feat:`, `fix:`, `docs:`, `chore:`, `test:`
- Pas de push direct sur `main` ou `develop` : Pull Request obligatoire
- Avant chaque PR : `git pull --rebase origin develop`

## Problèmes fréquents

| Symptôme | Solution |
|---|---|
| `No spring.config.import property` | `application.yml` doit être dans `src/main/resources`, pas dans `src/main/java` |
| `Port ... already in use` | Changer le port ou arrêter le processus (`taskkill /PID <pid> /F`) |
| `UnsupportedClassVersionError` | Mauvais `JAVA_HOME` : vérifier `java -version` dans la fenêtre |
| `http2 exception` vers Firestore | Vérifier `FIRESTORE_EMULATOR_HOST` et que l'émulateur tourne sur 8089 |
