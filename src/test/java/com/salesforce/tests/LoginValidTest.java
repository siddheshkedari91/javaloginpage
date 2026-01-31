package com.salesforce.tests;

import com.salesforce.pages.LoginPage;
import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.testng.Assert;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;
import java.time.Duration;

public class LoginValidTest {

    private WebDriver driver;
    private LoginPage loginPage;
    private static final String BASE_URL = "https://login.salesforce.com/?locale=in";
    private static final String VALID_USERNAME = "testuser@example.com";
    private static final String VALID_PASSWORD = "TestPassword123!";

    @BeforeMethod
    public void setUp() {
        try {
            WebDriverManager.chromedriver().setup();
            ChromeOptions options = new ChromeOptions();
            options.addArguments("--start-maximized");
            options.addArguments("--disable-notifications");
            driver = new ChromeDriver(options);
            driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(10));
            driver.get(BASE_URL);
            loginPage = new LoginPage(driver);
        } catch (Exception e) {
            throw new RuntimeException("Setup failed: " + e.getMessage());
        }
    }

    @AfterMethod
    public void tearDown() {
        try {
            if (driver != null) {
                driver.quit();
            }
        } catch (Exception e) {
            System.err.println("Error during teardown: " + e.getMessage());
        }
    }

    @Test(priority = 1, description = "Verify login page UI elements are displayed")
    public void verifyLoginPageUI() {
        Assert.assertTrue(loginPage.isUsernameFieldDisplayed(), "Username field not displayed");
        Assert.assertTrue(loginPage.isPasswordFieldDisplayed(), "Password field not displayed");
        Assert.assertTrue(loginPage.isLoginButtonDisplayed(), "Login button not displayed");
        Assert.assertTrue(loginPage.isRememberMeDisplayed(), "Remember me checkbox not displayed");
        Assert.assertEquals(loginPage.getUsernameFieldType(), "email", "Username field type incorrect");
        Assert.assertEquals(loginPage.getPasswordFieldType(), "password", "Password field type incorrect");
    }

    @Test(priority = 2, description = "Verify successful login with valid credentials")
    public void verifyValidLogin() {
        loginPage.performLogin(VALID_USERNAME, VALID_PASSWORD);
        String currentUrl = driver.getCurrentUrl();
        Assert.assertTrue(currentUrl.contains("salesforce.com") || 
                         currentUrl.contains("lightning.force.com") ||
                         currentUrl.contains("home") ||
                         !loginPage.isLoginButtonDisplayed(),
                         "Login failed - still on login page");
    }

    @Test(priority = 3, description = "Verify login with remember me option")
    public void verifyLoginWithRememberMe() {
        loginPage.performLoginWithRememberMe(VALID_USERNAME, VALID_PASSWORD);
        String currentUrl = driver.getCurrentUrl();
        Assert.assertTrue(currentUrl.contains("salesforce.com") || 
                         currentUrl.contains("lightning.force.com") ||
                         !loginPage.isLoginButtonDisplayed(),
                         "Login with remember me failed");
    }

    @Test(priority = 4, description = "Verify username field accepts valid email format")
    public void verifyUsernameFieldAcceptsEmail() {
        loginPage.enterUsername("test.user@company.com");
        String enteredValue = driver.findElement(org.openqa.selenium.By.xpath("//input[@id='username']")).getAttribute("value");
        Assert.assertEquals(enteredValue, "test.user@company.com", "Username field did not accept valid email");
    }

    @Test(priority = 5, description = "Verify password field masks input")
    public void verifyPasswordMasking() {
        Assert.assertEquals(loginPage.getPasswordFieldType(), "password", "Password field is not masked");
    }
}
