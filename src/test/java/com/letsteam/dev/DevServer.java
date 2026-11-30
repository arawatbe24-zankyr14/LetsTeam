package com.letsteam.dev;

import org.apache.catalina.Context;
import org.apache.catalina.WebResourceRoot;
import org.apache.catalina.startup.Tomcat;
import org.apache.catalina.webresources.DirResourceSet;
import org.apache.catalina.webresources.StandardRoot;

import java.io.File;

/**
 * Local development server: starts the application with an embedded
 * Apache Tomcat 10.1 on http://localhost:8080, exactly the same container
 * version that the WAR is deployed to.
 *
 * <p>This class lives in the test sources, so it is never packaged into the
 * WAR. Start it with:</p>
 *
 * <pre>mvn test-compile exec:java</pre>
 */
public final class DevServer {

    private DevServer() {
    }

    public static void main(String[] args) throws Exception {
        String portValue = System.getenv().getOrDefault("PORT", "8080");
        int port = Integer.parseInt(portValue);

        File webappDirectory = new File("src/main/webapp");
        File classesDirectory = new File("target/classes");

        Tomcat tomcat = new Tomcat();
        tomcat.setBaseDir(new File("target/tomcat").getAbsolutePath());
        tomcat.setPort(port);
        tomcat.getConnector();

        Context context = tomcat.addWebapp("", webappDirectory.getAbsolutePath());

        // Make the compiled classes visible to the web application.
        WebResourceRoot resources = new StandardRoot(context);
        resources.addPreResources(
                new DirResourceSet(resources, "/WEB-INF/classes", classesDirectory.getAbsolutePath(), "/"));
        context.setResources(resources);

        tomcat.start();
        System.out.println("LetsTeam dev server started on http://localhost:" + port);
        tomcat.getServer().await();
    }
}
