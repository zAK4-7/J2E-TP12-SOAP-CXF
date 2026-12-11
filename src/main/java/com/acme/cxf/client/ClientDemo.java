package com.acme.cxf.client;

import com.acme.cxf.api.HelloService;
import jakarta.xml.ws.Service;
import java.net.URL;
import javax.xml.namespace.QName;

/**
 * Minimal JAX-WS client: no stub generation needed, the proxy is built from
 * the WSDL at runtime.
 */
public class ClientDemo {

    public static void main(String[] args) throws Exception {
        URL wsdl = new URL("http://localhost:8080/services/hello?wsdl");
        QName qname = new QName("http://api.cxf.acme.com/", "HelloService");
        Service service = Service.create(wsdl, qname);
        HelloService port = service.getPort(HelloService.class);

        System.out.println(port.sayHello("ClientJava"));
        System.out.println(port.findPersonById("P-777").getName());
    }
}