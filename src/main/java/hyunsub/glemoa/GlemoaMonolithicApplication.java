package hyunsub.glemoa;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class GlemoaMonolithicApplication {

    public static void main(String[] args) {
        SpringApplication.run(GlemoaMonolithicApplication.class, args);
    }
}
