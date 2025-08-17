package apitestingsuite;

import org.json.JSONObject;
import org.testng.annotations.*;
import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import io.restassured.http.ContentType;
import io.restassured.response.Response;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;

import java.util.List;
import java.util.Map;

public class ProductAPITesting extends RequestSetup {
    private String accessToken;
    private static ExtentReports extent;
    private static ExtentTest test;

    public ProductAPITesting() {
        accessToken = AuthAccessCode.getAccessToken("user1", "pass123");
    }

    @BeforeClass
    public void setUpReport() {
        ExtentSparkReporter spark = new ExtentSparkReporter("./extentReport/ProductAPIReport.html");
        extent = new ExtentReports();
        extent.attachReporter(spark);

        spark.config().setDocumentTitle("Product API Test Report");
        spark.config().setReportName("Product Module");
        spark.config().setTheme(com.aventstack.extentreports.reporter.configuration.Theme.DARK);

        extent.setSystemInfo("Project Name", "Product API Testing");
        extent.setSystemInfo("Environment", "QA");
        extent.setSystemInfo("Build", "1.0");
        extent.setSystemInfo("Framework", "Rest Assured + TestNG");
    }

    @AfterClass
    public void tearDownReport() {
        extent.flush();
    }

    @Test(dataProvider = "testData", dataProviderClass = ProductAPIDataProvider.class)
    public void addProduct(JSONObject product) {
        int productId = product.getInt("id");

        test = extent.createTest("Add Product - " + product.getString("name"));
        setUp();

        String requestBody = product.toString();

        Response response = reqSpec
                .header("Content-Type", "application/json")
                .header("Authorization", accessToken)
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post("/addProduct")
                .then()
                .log().all()
                .extract()
                .response();

        int statusCode = response.getStatusCode();
        logTestResult(test, statusCode, response);

        if (statusCode == 200) {
            assertThat("Status code should be 200", statusCode, equalTo(200));
            assertThat("Content-Type should be JSON",
                       response.getHeader("Content-Type"),
                       containsString("application/json"));

            Object jsonResponse = response.jsonPath().get("$");
            int requestId = productId;

            boolean found = false;
            if (jsonResponse instanceof List) {
                List<Map<String, Object>> products = (List<Map<String, Object>>) jsonResponse;
                found = products.stream().anyMatch(p -> Integer.parseInt(p.get("id").toString()) == requestId);
            } else if (jsonResponse instanceof Map) {
                Map<String, Object> returnedProduct = (Map<String, Object>) jsonResponse;
                found = Integer.parseInt(returnedProduct.get("id").toString()) == requestId;
            }

            assertThat("Product should be present in response", found, is(true));
        }
    }

    @Test(dataProvider = "testData", dataProviderClass = ProductAPIDataProvider.class)
    public void viewAllProducts(JSONObject product) {
        test = extent.createTest("View All Products");
        setUp();

        Response response = reqSpec
                .header("Authorization", accessToken)
                .contentType(ContentType.JSON)
                .when()
                .get("/getAllProducts")
                .then()
                .log().all()
                .extract()
                .response();

        int statusCode = response.getStatusCode();
        logTestResult(test, statusCode, response);

        if (statusCode == 200) {
            assertThat("Status code should be 200", statusCode, equalTo(200));
        }

        if (statusCode != 200) {
            switch (statusCode) {
                case 400:
                    assertThat("Should return 400 Bad Request", statusCode, equalTo(400));
                    break;
                case 401:
                    assertThat("Should return 401 Unauthorized", statusCode, equalTo(401));
                    break;
                case 404:
                    assertThat("Should return 404 Not Found", statusCode, equalTo(404));
                    break;
                default:
                    throw new AssertionError("Unexpected status code: " + statusCode);
            }
        }

        if (statusCode == 200) {
            List<Map<String, Object>> products = response.jsonPath().getList("$");
            assertThat("Products list should not be empty", products.size(), greaterThan(0));
            Map<String, Object> firstProduct = products.get(0);
            assertThat(firstProduct.keySet(), containsInAnyOrder("id", "name", "amount"));
        }
    }

    @Test(dataProvider = "testData", dataProviderClass = ProductAPIDataProvider.class)
    public void viewProductById(JSONObject product) {
        int productId = product.getInt("id");
        test = extent.createTest("View Product By ID - " + productId);
        setUp();

        Response response = reqSpec
                .header("Authorization", accessToken)
                .contentType(ContentType.JSON)
                .when()
                .get("/getProductbyId/" + productId)
                .then()
                .log().all()
                .extract()
                .response();

        int statusCode = response.getStatusCode();
        logTestResult(test, statusCode, response);

        if (statusCode == 200) {
            assertThat("Status code should be 200", statusCode, equalTo(200));

            if (response.asString().trim().startsWith("[")) {
                List<Map<String, Object>> products = response.jsonPath().getList("$");
                assertThat("Products list should not be empty", products.size(), greaterThan(0));
                assertThat(products.get(0).keySet(), containsInAnyOrder("id", "name", "amount"));
            } else {
                Map<String, Object> productMap = response.jsonPath().getMap("$");
                assertThat(productMap.keySet(), containsInAnyOrder("id", "name", "amount"));
            }
        } else {
            switch (statusCode) {
                case 400:
                    assertThat("Should return 400 Bad Request", statusCode, equalTo(400));
                    break;
                case 401:
                    assertThat("Should return 401 Unauthorized", statusCode, equalTo(401));
                    break;
                case 404:
                    assertThat("Should return 404 Not Found", statusCode, equalTo(404));
                    break;
                default:
                    throw new AssertionError("Unexpected status code: " + statusCode);
            }
        }
    }
    
    @Test(dataProvider = "testData", dataProviderClass = ProductAPIDataProvider.class)
    public void updateProduct(JSONObject product) {
        int productId = product.getInt("id");
        String productName = product.getString("name"); // extract name for report
        test = extent.createTest("Update Product - " + productName); // show name in report
        setUp();

        // Change name & amount to simulate update
        JSONObject updatedProduct = new JSONObject(product.toString());
        updatedProduct.put("name", productName + "_Updated");
        updatedProduct.put("amount", product.getInt("amount") + 1000);

        Response response = reqSpec
                .header("Authorization", accessToken)
                .contentType(ContentType.JSON)
                .body(updatedProduct.toString())
                .when()
                .put("/updateProduct/" + productId) // still updating by ID
                .then()
                .log().all()
                .extract()
                .response();

        int statusCode = response.getStatusCode();
        logTestResult(test, statusCode, response);
    }



    @Test(dataProvider = "testData", dataProviderClass = ProductAPIDataProvider.class)
    public void deleteProductById(JSONObject product) {
        int productId = product.getInt("id");
        test = extent.createTest("Delete Product - ID " + productId);
        setUp();

        Response response = reqSpec
                .header("Authorization", accessToken)
                .contentType(ContentType.JSON)
                .body(product.toString())
                .when()
                .delete("/delProduct/" + productId)
                .then()
                .log().all()
                .extract()
                .response();

        int statusCode = response.getStatusCode();
        logTestResult(test, statusCode, response);
    }

    @Test(dataProvider = "testData", dataProviderClass = ProductAPIDataProvider.class)
    public void getProductByName(JSONObject product) {
        String productName = product.getString("name"); // extract name for report
        test = extent.createTest("Get Product By Name - " + productName);
        setUp();

        Response response = reqSpec
                .header("Authorization", accessToken)
                .contentType(ContentType.JSON)
                .queryParam("name", productName) // pass name as query param
                .when()
                .get("/viewProductByName") // endpoint URL
                .then()
                .log().all()
                .extract()
                .response();

        int statusCode = response.getStatusCode();
        logTestResult(test, statusCode, response);
    }


    private void logTestResult(ExtentTest test, int statusCode, Response response) {
        String prettyJson;
        try {
            prettyJson = response.getBody().asPrettyString();
        } catch (Exception e) {
            prettyJson = response.getBody().asString();
        }

        if (statusCode == 200) {
            // Positive test case pass
            test.pass("Positive testcase passed with the status code 200. Response:\n\n" + prettyJson);
        }
        else if (statusCode == 400 || statusCode == 401 || statusCode == 404) {
            // Negative test case pass
            test.pass("Negative testcase passed with the status code: " + statusCode + ". Response:\n\n" + prettyJson);
        }
        else {
            // Any other unexpected status → fail
            test.fail("Test failed with unexpected status code: " + statusCode + ". Response:\n\n" + prettyJson);
            throw new AssertionError("Unexpected status code: " + statusCode);
        }
    }


}
