# J2E-TP12 — Service SOAP avec Apache CXF (JAX-WS, JAXB, WSDL, WS-Security)

TP 12 du cours *Architecture Microservices* — service SOAP publié avec **Apache CXF 4**, modèle **JAXB**, contrat **WSDL** généré et authentification **WS-Security UsernameToken**.

## Stack

`Java 17` · `Maven` · `Apache CXF 4.0.3` · `JAX-WS` · `JAXB` · `WSS4J` · `JUnit 5`

## Lancer

```bash
mvn -q -DskipTests package     # build
mvn exec:java                  # endpoint simple sur http://localhost:8080/services/hello
mvn test                       # tests d'intégration (Jetty embarqué, port 18080)
```

| Endpoint | Usage |
|---|---|
| `/services/hello?wsdl` | contrat WSDL du service |
| `/services/hello` | endpoint non sécurisé |
| `/services/hello-secure?wsdl` | contrat de l'endpoint sécurisé (`SecureServer`) |

Utilisateur WS-Security de démonstration : `student / secret123` (PasswordText).

## Architecture

```
model/Person.java            POJO JAXB (@XmlRootElement, @XmlElement)
api/HelloService.java        contrat JAX-WS (@WebService, @WebMethod, @WebParam, @WebResult)
impl/HelloServiceImpl.java   logique métier (endpointInterface)
security/UTPasswordCallback  callback WSS4J (UsernameToken)
Server.java                  publication de l'endpoint simple (JaxWsServerFactoryBean)
SecureServer.java            publication + WSS4JInInterceptor (action=UsernameToken)
client/ClientDemo.java       client JAX-WS sans génération de stubs
```

## WSDL — les cinq sections

| Section | Contenu |
|---|---|
| `types` | schéma XSD, dont le complex type `Person` dérivé de la classe JAXB |
| `messages` | messages d'entrée/sortie de chaque opération |
| `portType` | interface logique (`SayHello`, `FindPerson`) |
| `binding` | transport SOAP sur HTTP |
| `service` | endpoint réel : `http://localhost:8080/services/hello` |

## WS-Security

```java
Map<String, Object> inProps = new HashMap<>();
inProps.put("action", "UsernameToken");
inProps.put("passwordType", "PasswordText");
inProps.put("passwordCallbackRef", new UTPasswordCallback(Map.of("student", "secret123")));
server.getEndpoint().getInInterceptors().add(new WSS4JInInterceptor(inProps));
```

Sans en-tête `wsse:Security`, CXF renvoie une **SOAP Fault** : c'est vérifié par un test.

En production : `PasswordDigest` au lieu de `PasswordText`, HTTPS obligatoire, puis signature et chiffrement des messages.

## Tests

**5/5** — `HelloServiceIntegrationTest` démarre un vrai serveur Jetty embarqué :

| Test | Vérifie |
|---|---|
| `wsdlShouldBeExposedAndDeclareBothOperations` | WSDL téléchargeable, contient `SayHello`, `FindPerson`, `Person` |
| `sayHelloShouldReturnTheGreeting` | appel SOAP réel via proxy JAX-WS |
| `findPersonShouldReturnAJaxbDeserializedObject` | désérialisation JAXB de `Person` |
| `securedEndpointShouldRejectACallWithoutToken` | SOAP Fault sans UsernameToken |
| `passwordCallbackShouldResolveKnownAndUnknownUsers` | callback WSS4J (utilisateur connu / inconnu) |

## Pièges rencontrés

1. **OpenSAML injoignable** — `cxf-rt-ws-security` tire les artefacts `org.opensaml` depuis `build.shibboleth.net`. Ces dépendances SAML sont inutiles pour UsernameToken : elles sont exclues du POM pour que le build reste 100 % sur Maven Central.
2. **`jakarta.xml.ws` absent** — l'API JAX-WS n'est plus dans le JDK depuis Java 11 ; il faut `jakarta.xml.ws-api` explicitement.

Auteur : [zAK4-7](https://github.com/zAK4-7)