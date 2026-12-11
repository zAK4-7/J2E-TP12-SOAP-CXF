package com.acme.cxf;

import com.acme.cxf.impl.HelloServiceImpl;
import com.acme.cxf.security.UTPasswordCallback;
import java.util.HashMap;
import java.util.Map;
import org.apache.cxf.endpoint.Server;
import org.apache.cxf.jaxws.JaxWsServerFactoryBean;
import org.apache.cxf.ws.security.wss4j.WSS4JInInterceptor;

/**
 * Publishes the secured endpoint: a UsernameToken WS-Security header is
 * required on every request. Without it CXF returns a SOAP Fault.
 *
 * WSDL: http://localhost:8080/services/hello-secure?wsdl
 */
public class SecureServer {

    public static void main(String[] args) {
        Map<String, Object> inProps = new HashMap<>();
        inProps.put("action", "UsernameToken");
        inProps.put("passwordType", "PasswordText");
        inProps.put("passwordCallbackRef", new UTPasswordCallback(Map.of("student", "secret123")));

        WSS4JInInterceptor wssIn = new WSS4JInInterceptor(inProps);

        JaxWsServerFactoryBean factory = new JaxWsServerFactoryBean();
        factory.setServiceClass(HelloServiceImpl.class);
        factory.setAddress("http://localhost:8080/services/hello-secure");
        Server server = factory.create();
        server.getEndpoint().getInInterceptors().add(wssIn);

        System.out.println("Secure WSDL: http://localhost:8080/services/hello-secure?wsdl");
    }
}