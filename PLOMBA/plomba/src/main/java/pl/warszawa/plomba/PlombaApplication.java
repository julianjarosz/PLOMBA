package pl.warszawa.plomba;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
public class PlombaApplication {

  public static void main(String[] args) {
    System.out.println("Hello World!");
    SpringApplication.run(PlombaApplication.class, args);
  }

  public static boolean isWorking() {
    return true;
  }
}
