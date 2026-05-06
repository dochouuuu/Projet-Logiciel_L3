# Projet Images : Gestion et Recherche d’Images

Ce projet est une application **client–serveur** permettant de :

- stocker des images,
- gérer leurs métadonnées (nom, dimensions),
- associer des mots-clés aux images,
- rechercher des images par similarité (histogrammes) ou selon plusieurs critères.

Le projet est composé de deux parties :

- un **backend Java / Spring Boot** connecté à une base PostgreSQL,
- un **frontend Vue.js** permettant d’interagir avec les images.

---

# Auteurs

- **Sahar Aabo-Aljaloo**
- **Tran Minh Chau Do**
- **Lea Drion**

Projet réalisé dans le cadre de l'UE _Projet de Développement Logiciel_ (L3 Informatique, Université de Bordeaux).

## Compatibilité du serveur

Le serveur a été développé avec :

- **Java JDK 21**
- **Spring Boot 3.5.x**
- **Spring JDBC**
- **PostgreSQL**

### Systèmes testés

- Windows 11
- Ubuntu 22.04

---

## Compatibilité du client

Le côté client a été développé avec :

- **TypeScript**
- **Vue.js 3.x**

### Navigateurs testés

- Google Chrome (version 120+)
- Firefox (version 120+)

---

# Lancer le projet

Le backend et le frontend peuvent être lancés séparément ou ensemble.

## Backend

```bash
cd backend/
source java21.env
mvn clean compile
mvn spring-boot:run
```

Une fois lancé, le serveur backend est accessible sur : http://localhost:8080

## Frontend

```bash
cd frontend/
export PATH=/opt/users/Node.js/bin:$PATH
npm run dev
```

Le client est accessible sur : http://localhost:5173

## Lancer l’application complète

Il est également possible de lancer l’application en une seule fois depuis la racine du projet :

```bash
source java21.env
export PATH=/opt/users/Node.js/bin:$PATH
mvn clean install
mvn --projects backend spring-boot:run
```

Cette commande compile le projet et démarre le serveur backend, qui sert ensuite l’application.
Le projet est alors accessible sur : http://localhost:8080

Si vous rencontrez des erreurs liées aux tests unitaires lors du lancement, vous pouvez forcer l'exécution en ignorant les tests avec l'option -DskipTests :

```
mvn --projects backend spring-boot:run -DskipTests
```

ou sinon désactivez seulement le test BackendApplicationTests.java en ajoutant les 2 lignes suivantes :
import org.junit.jupiter.api.Disabled;

et au dessus de @SpringBootTest :
@Disabled("Empêche le contexte de charger et donc de passer les autres tests")

## Exécuter les tests

À cause du cache du système de fichiers réseau, il est fortement recommandé de nettoyer les fichiers générés avant de lancer les tests :

```bash
# Supprimer les anciens fichiers frontend copiés dans le backend
rm -rf backend/src/main/resources/public/*
mvn clean
mvn test
```

Si vous avez déjà compilé ou lancé les tests et que vous voulez redémarrer le serveur, pensez à nettoyer les fichiers avec rm -rf backend/src/main/resources/public/\* avant de relancer.
