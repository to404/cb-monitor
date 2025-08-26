package com.example.cbmonitor.util;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.devtools.DevTools;
import org.openqa.selenium.devtools.v127.network.Network;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedCondition;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.example.cbmonitor.controller.vo.QuoteSaveVo;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.thread.ThreadUtil;
import cn.hutool.core.util.ReUtil;
import cn.hutool.core.util.StrUtil;
import jakarta.annotation.PostConstruct;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;

@Component
@Slf4j
public class cbMonitor {

    // 新增请求追踪字段
    private String currentRequestId;
    private CompletableFuture<String> currentResponseFuture;
    private String currentOperateType = "";


    private static final String QUOTE_URL_REG = "^https://my.cargoboard.com/app/api/v1/acquisition/[^/]+/products/?$";
    private static final String LOCATION_URL = "https://my.cargoboard.com/app/api/v1/autocomplete/location";

    private final String INDEX_URL = "https://my.cargoboard.com/en-de";

    private ChromeDriver driver;
    private final String port = "9222";
    Process process = null;

    @Value("${chrome.path:/Applications/Chrome3.app/Contents/MacOS/Google Chrome}")
    private String chromePath;
    @Value("${chrome.driver:/Users/omochi/.bash_profile_d/chromedriver}")
    private String chromeDriverPath;
    @Value("${chrome.userDir:/Applications/Chrome3.app/userDir}")
    private String userDir;

    @PostConstruct
    public void cb_monitor() {
        startChrome();
        preDriver();
        //打开页面
        driver.get(INDEX_URL);

    }

    @Scheduled(fixedRate = 30 * 60 * 1000) // 每30分钟执行一次
    public void scheduledRefresh() {
        log.info("执行定时刷新页面操作");
        try {
            driver.navigate().refresh();
        }catch(WebDriverException e) {
            log.error("定时刷新失败：driver连接失败，开始重置浏览器", e);
            driver.quit();
            if(process != null && process.isAlive()){
                process.destroy();
            }
            cb_monitor();
            log.error("重置浏览器完成");
        } catch (Exception e) {
            log.error("定时刷新失败", e);
        }
        log.info("执行定时刷新页面操作完成");
    }


    private static void waitToClick(WebDriver driver, By byInput) {
        new WebDriverWait(driver, Duration.ofSeconds(10))
                .until(ExpectedConditions.elementToBeClickable(byInput));
    }
    private static void waitToDisplay(WebDriver driver, By byInput) {
        new WebDriverWait(driver, Duration.ofSeconds(10))
                .until((ExpectedCondition<Boolean>) d -> driver.findElement(byInput).isDisplayed());
    }

    private void startChrome() {
        String command1 = chromePath;
        String command2 = "--remote-debugging-port=" + port;
        String command3 = "--user-data-dir="+userDir;
        ProcessBuilder processBuilder = new ProcessBuilder(command1, command2, command3);
        processBuilder.redirectErrorStream(true);
        try {
            process = processBuilder.start();
        } catch (IOException e) {
            log.error("启动chrome失败！！！！####", e);
        }
    }

    private void preDriver() {
        //设置驱动
        System.setProperty("webdriver.chrome.driver", chromeDriverPath);

        //声明ChromeOptions
        ChromeOptions options = new ChromeOptions();
        options.setExperimentalOption("debuggerAddress", "127.0.0.1:" + port);
//        options.setExperimentalOption("excludeSwitches", new String[]{"enable-automation"});
        options.addArguments("--disable-blink-features=AutomationControlled");
        options.setPageLoadStrategy(PageLoadStrategy.EAGER);


        driver = new ChromeDriver(options);

        startListener();

//        driver.manage().timeouts().pageLoadTimeout(Duration.ofMinutes(30));
//        driver.manage().timeouts().implicitlyWait(Duration.ofMinutes(30));
//        driver.manage().timeouts().scriptTimeout(Duration.ofMinutes(10));


        //设置浏览器窗口大小
//        driver.manage().window().setSize(new org.openqa.selenium.Dimension(800, 1850));
    }

    @SneakyThrows
    public String startCbQuotation(QuoteSaveVo req) {

        before();

        log.info(" 开始查询输入订单---");
        this.currentOperateType = "quote";


        log.info("填写发货人和收货人信息");
        WebElement shipper = driver.findElement(By.xpath("//*[@id=\"pickUpLocation\"]"));
        if(!StrUtil.equals(shipper.getAttribute("value"), req.getCollectionPlaceTitle()+" - "+req.getCollectionCountryCode())){
            shipper.click();
            shipper.clear();
            shipper.sendKeys(req.getCollectionPlaceTitle());
        }

        WebElement consignee = driver.findElement(By.xpath("//*[@id=\"deliveryLocation\"]"));
        if(!StrUtil.equals(consignee.getAttribute("value"), req.getDeliveryPlaceTitle()+" - "+req.getDeliveryCountryCode())){
            consignee.click();
            consignee.clear();
            consignee.sendKeys(req.getDeliveryPlaceTitle());
        }
        ThreadUtil.sleep(1000);

        if(req.getShippingType().equals("LTL")){
            ltlRun(req);
        }else {
            ftlRun(req);
        }

        // 点击地址下拉框，选择地址
        clickLocations();

        ThreadUtil.sleep(1500);
//        // 验证人机校验
//        By verifyYouAreHuman = By.cssSelector("#aPYp3 > div > label > input[type=checkbox]");
//        WebElement reboot = driver.findElement(verifyYouAreHuman);
//        if(reboot.isDisplayed() && reboot.isEnabled()) {
//            reboot.click();
//            ThreadUtil.sleep(5000);
//        }

//        for (QuoteSaveVo.CargoInfoLTLVo ltl : req.getCargoInfo().getLtl()) {
//
//        }



//        // 点击前生成请求标记
//        driver.executeScript(
//                "window.currentCbRequestId = arguments[0];",
//                currentRequestId
//        );

        log.info("校验人机");
        clickRenji();

        log.info("点击报价按钮");
        By quoteLocator = By.cssSelector("#validation-wrapper > button");
        waitToClick(driver, quoteLocator);
        WebElement quote = driver.findElement(quoteLocator);
        // 使用 Actions 模拟人类点击
        new Actions(driver)
                .moveToElement(quote)
                .click()
                .click()
                .perform();

        // 模拟鼠标点击操作，模仿人类行为
//        HumanLikeClickDemo.mouseClick(driver, quote);

        return currentResponseFuture.get(30, TimeUnit.SECONDS);
    }

    private void ftlRun(QuoteSaveVo req) {
        log.info("开始填写ftl货物");
        By ftl = By.cssSelector("#direct-tab");
        driver.findElement(ftl).click();
    }

    public void ltlRun(QuoteSaveVo req) {
        // 开始ltl货物填写
        log.info("开始填写ltl货物, {}", req.getCargoInfo().getLtl());
        By ltlTab = By.cssSelector("#groupage-tab");
        driver.findElement(ltlTab).click();
        List<QuoteSaveVo.CargoInfoLTLVo> ltls = req.getCargoInfo().getLtl();
        for (int index = 0; index < ltls.size(); index++) {
            QuoteSaveVo.CargoInfoLTLVo ltl = ltls.get(index);
            ThreadUtil.sleep(1000);
            if (ltl.getPackagingLength() >0) {
                List<WebElement> lens = driver.findElements(By.xpath("//*[@id=\"package-unit-length\"]"));
                WebElement len = lens.get(index);
                len.click();
                len.clear();
                len.sendKeys(ltl.getPackagingLength() + "");
            }
            if (ltl.getPackagingWidth() > 0) {
                List<WebElement> widths = driver.findElements(By.xpath("//*[@id=\"package-unit-width\"]"));
                WebElement width = widths.get(index);
                width.click();
                width.clear();
                width.sendKeys(ltl.getPackagingWidth() + "");
            }
            if (ltl.getPackagingHeight() > 0) {
                List<WebElement> heights = driver.findElements(By.xpath("//*[@id=\"package-unit-height\"]"));
                WebElement height = heights.get(index);
                height.click();
                height.clear();
                height.sendKeys(ltl.getPackagingHeight() + "");
            }
            if (ltl.getPackagingWeight() > 0) {
                List<WebElement> weights = driver.findElements(By.xpath("//*[@id=\"packageWeight\"]"));
                WebElement weight = weights.get(index);
                weight.click();
                weight.clear();
                weight.sendKeys(ltl.getPackagingWeight() + "");
            }
            if (ltl.getPackagingCount() > 0) {
                List<WebElement> counts = driver.findElements(By.xpath("//*[@id=\"package-quantity\"]"));
                WebElement count = counts.get(index);
                count.click();
                count.clear();
                count.sendKeys(ltl.getPackagingCount() + "");

                // 点击是否堆叠
                if(ltl.getPackagingCount()>1) {
                    clickAsync("#stackable_" + index);
                }
            }
            if(index != ltls.size() - 1){
                // 点击添加包装
                //*[@id="groupage"]/div[2]/div/div[1]/span
                //*[@id="groupage"]/div[3]/div/div[1]/span
                //*[@id="groupage"]/div[4]/div/div[1]/span
                //*[@id="groupage"]/div[2]/div/div/span
                //*[@id="groupage"]/div[2]/div/div/span/span
                //*[@id="groupage"]/div[3]/div/div/span/span
                driver.findElement(By.xpath("//*[@id=\"groupage\"]/div[" + (index + 2) + "]/div/div/span")).click();
//                ThreadUtil.sleep(1000);
            }
        }
    }

    @Async
    public void clickLocationsAsync() {
        ThreadUtil.sleep(3000);
        clickLocations();
    }

    @Async
    public void clickAsync(String css) {
        ThreadUtil.sleep(1000);
        clickByCss(css);
    }

    private void clickLocations() {
        clickLocationsByXpath("#autocomplete-result-0");
        clickRenji();
    }
    private void clickRenji() {
        clickLocationsByXpath("#ppIS7 > div > label > input[type=checkbox]");
    }

    @SneakyThrows
    private void clickLocationsByXpath(String xpath) {
        By location = By.cssSelector(xpath);
//        waitToClick(driver, location);
        List<WebElement> locations = driver.findElements(location);
        if(CollUtil.isNotEmpty(locations)){
            locations.getFirst().click();
        }
    }

    @SneakyThrows
    private void clickByCss(String css) {
        By location = By.cssSelector(css);
//        waitToClick(driver, location);
        List<WebElement> locations = driver.findElements(location);
        if(CollUtil.isNotEmpty(locations)){
            locations.getFirst().click();
        }
    }

    @SneakyThrows
    public String location(String location, String pos) {

        before();
        log.info(" 开始查询地址---");
        this.currentOperateType = "location";

        By loc;
        if(StrUtil.equals(pos, "2")){
            loc = By.xpath("//*[@id=\"deliveryLocation\"]");
        }else {
            loc = By.xpath("//*[@id=\"pickUpLocation\"]");
        }


        WebElement element = driver.findElement(loc);
        String locationValue = element.getAttribute("value");
        if(StrUtil.startWith(locationValue, location)){
            currentResponseFuture.complete(locationValue);
            return "{}";
        }
        element.click();
        element.clear();
        element.sendKeys(location);

        // 异步点击地址下拉框，选择地址
        clickLocationsAsync();

        return currentResponseFuture.get(15, TimeUnit.SECONDS);
    }


    // 前置操作，生成唯一请求ID
    private void before() {
        // 生成唯一请求ID（前8位时间戳）
        currentResponseFuture = new CompletableFuture<>();

        gotoStartPage();

        // 开始监听请求
        startListener();
    }

    public void gotoStartPage(){
        String currentUrl = driver.getCurrentUrl();

        if (StrUtil.equals(getCurrentUrlWithoutParams(currentUrl), INDEX_URL)) {
            log.info("已经在首页，无需返回");
        }else if(StrUtil.startWith(currentUrl, "https://my.cargoboard.com/en-de/order/products/")){
            log.info("当前在结果页，返回并编辑询价");
            try {
                WebElement backBtn = driver.findElement(By.xpath("//*[@id=\"summary\"]/div/div/div/div[5]/div/div[1]/span"));
                new Actions(driver)
                        .moveToElement(backBtn)
                        .click()
                        .perform();
            }catch (Exception e) {
                log.info("当前为整车结果页");
            }
            try {
                WebElement backBtn = driver.findElement(By.xpath("//*[@id=\"summary\"]/div/div/div/div[3]/div/div[1]/span/label"));
                new Actions(driver)
                        .moveToElement(backBtn)
                        .click()
                        .perform();
                ThreadUtil.sleep(1000);
            }catch (Exception e) {
                log.info("当前为拼车结果页");
            }
        }else {
            driver.get(INDEX_URL);
        }
    }


    @Async
    public void reload(){
        driver.getDevTools().clearListeners();
        gotoStartPage();
    }

    @Async
    public void after(QuoteSaveVo req){
        driver.getDevTools().clearListeners();

        log.info("询价完成后续操作");

        if(req==null){
            log.info("地址抓取，无需后续操作");
            return;
        }
        if(req.getShippingType().equals("LTL") && req.getCargoInfo().getLtl().size() > 1){
            // 多票货直接新开页面
            driver.get(INDEX_URL);
        }

        String currentUrl = driver.getCurrentUrl();
        if(StrUtil.equals(getCurrentUrlWithoutParams(currentUrl), INDEX_URL)) {
            log.info("已经在首页，无需返回");
            return;
        }

        log.info("滚动页面到底部");
//        driver.executeScript("window.scrollTo(0, document.body.scrollHeight);");
        new Actions(driver)
                .sendKeys(Keys.END)
                .perform();

        log.info("保存询价");
        By saveOffer = By.xpath("//*[@id=\"summary\"]/div/div/div/div[5]/div/div[3]/span");
        waitToDisplay(driver, saveOffer);

        WebElement saveOfferBtn = driver.findElement(saveOffer);
        new Actions(driver)
                .moveToElement(saveOfferBtn)
                .click()
                .perform();

//        ThreadUtil.sleep(RandomUtil.randomInt(1_000, 3_000));
//        driver.findElement(By.xpath("//*[@id=\"summary\"]/div/div/div/div[5]/div/div[2]/span")).click();
//
//        driver.navigate().to(INDEX_URL);
//        startListener();
    }

    public void startListener(){

        DevTools devTools = driver.getDevTools();
        devTools.createSessionIfThereIsNotOne();

        // 清除旧的监听器（关键修改）
        devTools.clearListeners();

        // 在启用 Network 前添加
        devTools.send(Network.setCacheDisabled(true));
        // 启用网络请求监听
        devTools.send(Network.enable(Optional.empty(), Optional.empty(), Optional.empty()));

        // 监听请求阶段捕获ID
        devTools.addListener(Network.requestWillBeSent(), request -> {
            String url = request.getRequest().getUrl();
            if((StrUtil.equals(this.currentOperateType, "location") && StrUtil.equals(url, LOCATION_URL))
                    || (StrUtil.equals(this.currentOperateType, "quote") && ReUtil.contains(QUOTE_URL_REG, url))
            ) {
                currentRequestId = request.getRequestId().toString();
                log.info("捕获目标请求ID: {}", currentRequestId);
                log.info("目标请求: {}", request);
            }
        });

        // 监听响应阶段精准匹配
        devTools.addListener(Network.responseReceived(), response -> {
            if (!response.getRequestId().toString().equals(currentRequestId)) return;

            log.info("处理目标响应 ID: {}", currentRequestId);
            try {
                Network.GetResponseBodyResponse body = devTools.send(Network.getResponseBody(response.getRequestId()));
                currentResponseFuture.complete(body.getBody());
                log.info("响应 URL: {}, 状态码: {}", response.getResponse().getUrl(), response.getResponse().getStatus());
                log.info("响应结果: {} ", body.getBody());
            } catch (Exception e) {
                currentResponseFuture.completeExceptionally(e);
            } finally {
                currentRequestId = null;
            }
        });

    }


    /**
     * 获取当前URL，不包含查询参数部分。
     *
     * @return 不包含查询参数的URL
     */
    public static String getCurrentUrlWithoutParams(String currentUrl) {
        return StrUtil.subBefore(currentUrl, "?", false);
    }


//    public static void main(String[] args) {
//        System.out.println(ReUtil.contains("^https://my.cargoboard.com/app/api/v1/acquisition/\\[^/\\]+/products/?$", "https://my.cargoboard.com/en-de/order/products/323c0526-7e36-4188-bef8-93e9112e6cae"));
//    }

}
