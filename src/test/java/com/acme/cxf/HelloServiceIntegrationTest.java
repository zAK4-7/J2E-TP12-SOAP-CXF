package com.acme.cxf;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.acme.cxf.impl.HelloServiceImpl;
import jakarta.xml.ws.Service;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.xml.namespace.QName;
import org.apache.cxf.endpoint.Server;
import org.apache.cxf.jaxws.JaxWsServerFactoryBean;
import org.apache.cxf.ws.security.wss4j.WSS4JInInterceptor;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Integration tests on a real embedded Jetty server:
 * WSDL exposure, JAX-WS calls, and WS-Security enforcement.
 */
class HelloServiceIntegrationTest {

    private static final int PORT = 18080;
    private static final String BASE = "http://localhost:" + PORT;
    private static Server plain;
    private static Server secure;

    @BeforeAll
    static void startServers() {
        // Plain endpoint
        JaxWsServerFactoryBean plainFactory = new JaxWsServerFactoryBean();
        plainFactory.setServiceClass(HelloServiceImpl.class);
        plainFactory.setAddress(BASE + "/services/hello");
        plain = plainFactory.create();

        // Secured endpoint (UsernameToken / PasswordText)
        Map<String, Object> inProps = new HashMap<>();
        inProps.put("action", "UsernameToken");
        inProps.put("passwordType", "PasswordText");
        inProps.put("passwordCallbackRef",
                new com.acme.cxf.security.UTPasswordCallback(Map.of("student", "secret123")));

        JaxWsServerFactoryBean secureFactory = new JaxWsServerFactoryBean();
        secureFactory.setServiceClass(HelloServiceImpl.class);
        secureFactory.setAddress(BASE + "/services/hello-secure");
        secure = secureFactory.create();
        secure.getEndpoint().getInInterceptors().add(new WSS4JInInterceptor(inProps));
    }

    @AfterAll
    static void stopServers() {
        if (plain != null) {
            plain.stop();
        }
        if (secure != null) {
            secure.stop();
        }
    }

    private static com.acme.cxf.api.HelloService client(String path) throws Exception {
        URL wsdl = new URL(BASE + path + "?wsdl");
        QName qname = new QName("http://api.cxf.acme.com/", "HelloService");
        Service service = Service.create(wsdl, qname);
        return service.getPort(com.acme.cxf.api.HelloService.class);
    }

    @Test
    void wsdlShouldBeExposedAndDeclareBothOperations() throws Exception {
        String wsdl = new String(new URL(BASE + "/services/hello?wsdl").openStream().readAllBytes());

        assertTrue(wsdl.contains("SayHello"), "WSDL must declare SayHello");
        assertTrue(wsdl.contains("FindPerson"), "WSDL must declare FindPerson");
        assertTrue(wsdl.contains("Person"), "WSDL must declare the Person complex type");
    }

    @Test
    void sayHelloShouldReturnTheGreeting() throws Exception {
        assertEquals("Bonjour, Zakaria", client("/services/hello").sayHello("Zakaria"));
    }

    @Test
    void findPersonShouldReturnAJaxbDeserializedObject() throws Exception {
        com.acme.cxf.model.Person person = client("/services/hello").findPersonById("P-777");

        assertNotNull(person);
        assertEquals("Grace Hopper", person.getName());
        assertEquals(85, person.getAge());
    }

    @Test
    void securedEndpointShouldRejectACallWithoutToken() throws Exception {
        Exception thrown = org.junit.jupiter.api.Assertions.assertThrows(Exception.class,
                () -> client("/services/hello-secure").sayHello("Intruder"));

        String message = String.valueOf(thrown).toLowerCase();
        assertTrue(message.contains("security") || message.contains("fault") || message.contains("unauthorized"),
                "Expected a WS-Security fault, got: " + thrown);
    }

    @Test
    void passwordCallbackShouldResolveKnownAndUnknownUsers() throws Exception {
        com.acme.cxf.security.UTPasswordCallback callback =
                new com.acme.cxf.security.UTPasswordCallback(Map.of("student", "secret123"));

        org.apache.wss4j.common.ext.WSPasswordCallback known =
                new org.apache.wss4j.common.ext.WSPasswordCallback("student", 1);
        callback.handle(new javax.security.auth.callback.Callback[]{known});
        assertEquals("secret123", known.getPassword());

        org.apache.wss4j.common.ext.WSPasswordCallback unknown =
                new org.apache.wss4j.common.ext.WSPasswordCallback("ghost", 1);
        List<javax.security.auth.callback.Callback> list = new ArrayList<>();
        list.add(unknown);
        callback.handle(list.toArray(new javax.security.auth.callback.Callback[0]));
        org.junit.jupiter.api.Assertions.assertNull(unknown.getPassword());
    }
}