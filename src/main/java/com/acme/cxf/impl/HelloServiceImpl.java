package com.acme.cxf.impl;

import com.acme.cxf.api.HelloService;
import com.acme.cxf.model.Person;
import jakarta.jws.WebService;
import java.util.Map;

/**
 * Implementation bound to the contract through endpointInterface.
 * A small in-memory directory stands in for a database.
 */
@WebService(
        serviceName = "HelloService",
        portName = "HelloServicePort",
        endpointInterface = "com.acme.cxf.api.HelloService",
        targetNamespace = "http://api.cxf.acme.com/")
public class HelloServiceImpl implements HelloService {

    private static final Map<String, Person> DIRECTORY = Map.of(
            "P-1", new Person("P-1", "Ada Lovelace", 36),
            "P-777", new Person("P-777", "Grace Hopper", 85));

    @Override
    public String sayHello(String name) {
        return "Bonjour, " + (name == null ? "inconnu" : name);
    }

    @Override
    public Person findPersonById(String id) {
        Person person = DIRECTORY.get(id);
        return person != null ? person : new Person(id, "Inconnu", 0);
    }
}