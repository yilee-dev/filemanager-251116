package yilee.filemanager.security.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import yilee.filemanager.infra.storage.StorageProps;
import yilee.filemanager.security.config.jwt.JwtProperties;

@Configuration
@EnableConfigurationProperties({JwtProperties.class, StorageProps.class})
public class BasicConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

}
