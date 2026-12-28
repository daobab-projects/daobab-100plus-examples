package io.daobab.demo.dao;

import io.daobab.model.Entity;
import io.daobab.model.ResponseWrapper;
import io.daobab.query.base.Query;
import io.daobab.target.database.remote.RemoteDatabaseClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class SakilaRemote extends RemoteDatabaseClient {

    private final RestTemplate restTemplate = new RestTemplate();

    @Autowired
    private Environment environment;

    @Override
    protected ResponseWrapper callEndpoint(Query<? extends Entity, ?, ?> query, boolean singleResult) {

        //the endpoint (SakilaEndpoint) is served by this very application, so it must be running:
        //local.server.port is the port the web server actually listens on (also a random one in the tests)
        final String url = "http://localhost:" + port() + "/export/db";

        return restTemplate.postForObject(url,
                query.toRemote(singleResult),
                ResponseWrapper.class);
    }

    private String port() {
        return environment.getProperty("local.server.port", environment.getProperty("server.port", "9000"));
    }

}
