package com.crate.config;

import com.crate.adapter.out.sequencer.HttpSetSequencerAdapter;
import com.crate.adapter.out.sequencer.SequencerProperties;
import com.crate.application.port.out.SetSequencerPort;
import java.net.http.HttpClient;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** Monta o cliente HTTP do motor de set. */
@Configuration
@EnableConfigurationProperties(SequencerProperties.class)
public class SequencerConfig {

    @Bean
    SetSequencerPort setSequencerPort(RestClient.Builder builder, SequencerProperties properties) {
        // HTTP/1.1 fixo: o padrão do JDK tenta "upgrade" para HTTP/2 em http://, e o uvicorn
        // recusa o corpo do pedido (422). O motor é interno, não ganha nada com HTTP/2.
        var httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(properties.timeout())
                .build();
        var requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.timeout());
        var restClient = builder.baseUrl(properties.baseUrl().toString()).requestFactory(requestFactory).build();
        return new HttpSetSequencerAdapter(restClient);
    }
}
