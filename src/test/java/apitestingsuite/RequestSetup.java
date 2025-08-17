package apitestingsuite;

import io.restassured.RestAssured;
import io.restassured.specification.RequestSpecification;

public class RequestSetup {
    protected static RequestSpecification reqSpec;

    public static void setUp() {
        RestAssured.baseURI = "https://webapps.tekstac.com/OAuthRestApi/webapi";
        reqSpec = RestAssured.given()
                .header("Content-Type", "application/json");
    }
}
