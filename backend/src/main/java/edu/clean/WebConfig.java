//package edu.clean;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.context.annotation.Configuration;
//import org.springframework.web.servlet.config.annotation.*;
//import java.nio.file.Path;
//@Configuration class WebConfig implements WebMvcConfigurer{ @Value("${app.upload.dir}") String dir;
//  public void addResourceHandlers(ResourceHandlerRegistry r){ r.addResourceHandler("/uploads/**").addResourceLocations(Path.of(dir).toAbsolutePath().toUri().toString()); } }
//chatgpt

package edu.clean;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.*;
import java.nio.file.Path;
import java.nio.file.Files;
import java.io.IOException;

@Configuration
class WebConfig implements WebMvcConfigurer {

  @Value("${app.upload.dir}")
  String dir;

  @Override
  public void addResourceHandlers(ResourceHandlerRegistry registry) {
    try {
      Path uploadPath = Path.of(dir).toAbsolutePath().normalize();

      // Ensure the directory exists before serving photos
      Files.createDirectories(uploadPath);

      String location = uploadPath.toUri().toString();

      // Resource locations must end with /
      if (!location.endsWith("/")) {
        location += "/";
      }

      registry.addResourceHandler("/uploads/**")
              .addResourceLocations(location);

    } catch (IOException e) {
      throw new IllegalStateException(
              "Could not initialize photo upload directory", e
      );
    }
  }
}
