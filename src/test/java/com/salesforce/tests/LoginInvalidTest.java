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
import org.testng.annotations.DataProvider;
import java.time.Duration;

public class LoginInvalidTest {

    private WebDriver driver;
    private LoginPage loginPage;
    private static final String BASE_URL = "https://login.salesforce.com/?locale=in";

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

    @DataProvider(name = "invalidCredentials")
    public Object[][] getInvalidCredentials() {
        return new Object[][] {
            {"invalid@example.com", "wrongpassword"},
            {"testuser@example.com", ""},
            {"", "TestPassword123!"},
            {"notanemail", "password123"},
            {"test@domain", "pass"},
            {"user@.com", "password"},
            {"@example.com", "password123"}
        };
    }

    @DataProvider(name = "sqlInjectionInputs")
    public Object[][] getSqlInjectionInputs() {
        return new Object[][] {
            {"' OR '1'='1", "password"},
            {"admin'--", "password"},
            {"' OR 1=1 --", "password"},
            {"test@test.com", "' OR '1'='1"},
            {""; DROP TABLE users; --", "password"}
        };
    }

    @DataProvider(name = "xssInputs")
    public Object[][] getXssInputs() {
        return new Object[][] {
            {"<script>alert('xss')</script>", "password"},
            {"test@test.com", "<img src=x onerror=alert('xss')>"},
            {"javascript:alert('xss')", "password"}
        };
    }

    @Test(dataProvider = "invalidCredentials", priority = 1, description = "Verify login fails with invalid credentials")
    public void verifyInvalidLogin(String username, String password) {
        loginPage.performLogin(username, password);
        boolean isErrorDisplayed = loginPage.isErrorMessageDisplayed();
        boolean isLoginButtonStillPresent = loginPage.isLoginButtonDisplayed();
        Assert.assertTrue(isErrorDisplayed || isLoginButtonStillPresent, 
                         "Expected error message or login button to remain");
    }

    @Test(priority = 2, description = "Verify login fails with empty credentials")
    public void verifyEmptyCredentials() {
        loginPage.enterUsername("");
        loginPage.enterPassword("");
        loginPage.clickLoginButton();
        Assert.assertTrue(loginPage.isLoginButtonDisplayed() || loginPage.isErrorMessageDisplayed(), 
                         "Should remain on login page with empty credentials");
    }

    @Test(priority = 3, description = "Verify error message for invalid password")
    public void verifyErrorMessageForInvalidPassword() {
        loginPage.performLogin("validuser@test.com", "wrongpassword123");
        if (loginPage.isErrorMessageDisplayed()) {
            String errorMsg = loginPage.getErrorMessage();
            Assert.assertTrue(errorMsg.toLowerCase().contains("incorrect") || 
                            errorMsg.toLowerCase().contains("check") ||
                            errorMsg.toLowerCase().contains("invalid") ||
                            errorMsg.toLowerCase().contains("username"),
                            "Error message not as expected: " + errorMsg);
        } else {
            Assert.assertTrue(loginPage.isLoginButtonDisplayed(), "Login button should still be visible");
        }
    }

    @Test(priority = 4, description = "Verify login fails with only whitespace in fields")
    public void verifyWhitespaceCredentials() {
        loginPage.performLogin("   ", "   ");
        Assert.assertTrue(loginPage.isLoginButtonDisplayed() || loginPage.isErrorMessageDisplayed(), 
                         "Should not proceed with whitespace-only credentials");
    }

    @Test(priority = 5, description = "Verify long username input handling")
    public void verifyLongUsername() {
        String longUsername = "a".repeat(256) + "@test.com";
        loginPage.performLogin(longUsername, "password123");
        Assert.assertTrue(loginPage.isLoginButtonDisplayed() || loginPage.isErrorMessageDisplayed(), 
                         "Should handle long username appropriately");
    }

    @Test(priority = 6, description = "Verify special characters in password field")
    public void verifySpecialCharactersInPassword() {
        loginPage.performLogin("test@test.com", "!@#$%^&*()_+-=[]{}|;':\",./<>?");
        Assert.assertTrue(loginPage.isLoginButtonDisplayed() || loginPage.isErrorMessageDisplayed(), 
                         "Should handle special characters in password");
    }

    @Test(priority = 7, description = "Verify unicode characters handling")
    public void verifyUnicodeCharacters() {
        loginPage.performLogin("用户@test.com", "密码123");
        Assert.assertTrue(loginPage.isLoginButtonDisplayed() || loginPage.isErrorMessageDisplayed(), 
                         "Should handle unicode characters");
    }

    @Test(dataProvider = "sqlInjectionInputs", priority = 8, description = "Verify SQL injection protection")
    public void verifySqlInjectionProtection(String username, String password) {
        loginPage.performLogin(username, password);
        boolean isErrorDisplayed = loginPage.isErrorMessageDisplayed();
        boolean isLoginButtonPresent = loginPage.isLoginButtonDisplayed();
        Assert.assertTrue(isErrorDisplayed || isLoginButtonPresent, 
                         "SQL injection attempt should not bypass login");
    }

    @Test(dataProvider = "xssInputs", priority = 9, description = "Verify XSS protection")
    public void verifyXssProtection(String username, String password) {
        loginPage.performLogin(username, password);
        String pageSource = driver.getPageSource().toLowerCase();
        Assert.assertFalse(pageSource.contains("<script>") && pageSource.contains("alert"), 
                          "XSS vulnerability detected");
        Assert.assertTrue(loginPage.isLoginButtonDisplayed() || loginPage.isErrorMessageDisplayed(), 
                         "Should remain on login page after XSS attempt");
    }

    @Test(priority = 10, description = "Verify locked account handling")
    public void verifyLockedAccount() {
        for (int i = 0; i < 5; i++) {
            loginPage.performLogin("lockeduser@test.com", "wrongpassword" + i);
            driver.navigate().refresh();
            loginPage = new LoginPage(driver);
        }
        loginPage.performLogin("lockeduser@test.com", "wrongpassword");
        boolean isErrorDisplayed = loginPage.isErrorMessageDisplayed();
        String currentUrl = driver.getCurrentUrl();
        Assert.assertTrue(isErrorDisplayed || currentUrl.contains("login"), 
                         "Locked account should show error or remain on login");
    }
}
