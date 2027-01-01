package ma.mundiapolis.ebank;

import feign.RequestInterceptor;
import ma.mundiapolis.security.ServiceToken;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableFeignClients
@EnableScheduling
public class EbankServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(EbankServiceApplication.class, args);
    }

    /** Ajoute le jeton du service à chaque appel Feign. */
    @Bean
    RequestInterceptor jetonPourFeign(ServiceToken token) {
        return request -> request.header("Authorization", "Bearer " + token.value());
    }
}
