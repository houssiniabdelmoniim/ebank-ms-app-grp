# Sécuriser un microservice

Modèle à reprendre dans `credit-service`, `data-analytics-service` et `releves-service`.
L'exemple complet est `notification-service`.

## Qui vérifie quoi

| Où | Vérification | Réponse en cas de refus |
|---|---|---|
| Gateway | Le token est présent, valide et signé par Keycloak | 401 |
| Microservice | Le token est valide et l'utilisateur a le bon rôle | 401 ou 403 |
| Microservice | La donnée demandée appartient au client connecté | 403 ou 404 |

Le microservice revérifie le token, car son port reste joignable sans passer par la Gateway.

## Étapes

1. Ajouter les dépendances dans le `pom.xml` :

```xml
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-config</artifactId>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security-oauth2-resource-server</artifactId>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security-oauth2-resource-server-test</artifactId>
    <scope>test</scope>
</dependency>
```

2. Dans `application.properties`, garder seulement le nom du service et l'adresse de `config-service` :

```properties
spring.application.name=credit-service
spring.config.import=configserver:${CONFIG_SERVER_URL:http://localhost:8888}
```

L'adresse du realm Keycloak est déjà dans la configuration commune. Les réglages propres au service
(port, base de données) vont dans `config-service/src/main/resources/config-repo/<nom-du-service>.properties`.

3. Copier le package `security` de `notification-service` (`KeycloakRolesConverter` et `SecurityConfig`), puis adapter les règles :

```java
.authorizeHttpRequests(requests -> requests
        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
        .requestMatchers("/actuator/health").permitAll()
        .requestMatchers(HttpMethod.POST, "/credits").hasRole("CLIENT")
        .requestMatchers(HttpMethod.GET, "/credits/me").hasRole("CLIENT")
        .requestMatchers(HttpMethod.GET, "/credits").hasRole("CONSEILLER")
        .requestMatchers(HttpMethod.PUT, "/credits/*/decision").hasRole("CONSEILLER")
        .anyRequest().denyAll())
```

4. Lire l'identité du client dans le token, jamais dans l'URL ni dans le corps de la requête :

```java
@GetMapping("/credits/me")
public List<CreditResponse> findMyCredits(@AuthenticationPrincipal Jwt jwt) {
    return creditService.findByCustomer(jwt.getSubject());
}
```

5. Tester au moins trois cas : sans token (401), mauvais rôle (403), bon rôle (200).
   `NotificationRestControllerTests` montre comment faire.

## Appeler un autre microservice avec Feign

`ebank-service` montre comment faire pour appeler `customer-service` :

1. Dans `keycloak/ebank-realm.json`, un client confidentiel porte le nom du service, et son compte technique a le rôle `SERVICE`.
2. Le `pom.xml` contient `spring-boot-starter-security-oauth2-client`.
3. `config-repo/ebank-service.properties` active `spring.cloud.openfeign.oauth2` : Feign demande le token et l'ajoute à chaque appel.
4. Le service appelé autorise le rôle `SERVICE` sur les routes concernées.

`releves-service` devra faire de même pour lire les comptes dans `ebank-service`.

## Cas des outils MCP

`ebank-bot` appelle `/mcp` directement, sans token utilisateur. La règle `denyAll()` bloquerait ces appels :
un service qui expose des outils MCP doit prévoir une règle pour `/mcp`. La Gateway refuse déjà ce chemin
depuis l'extérieur, mais le port du service reste joignable sur la machine locale.
