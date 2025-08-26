package com.example.cbmonitor.util;

import lombok.SneakyThrows;
import org.openqa.selenium.*;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.Point;
import org.openqa.selenium.Rectangle;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import java.awt.*;
import java.awt.event.InputEvent;
import java.awt.geom.Point2D;
import java.util.Random;
import java.util.concurrent.TimeUnit;

public class HumanLikeClickDemo {

    private static final Random rand = new Random();

    @SneakyThrows
    public static void mouseClick(ChromeDriver driver,WebElement loginButton) {

        // 3. 获取元素屏幕绝对坐标
        Point elementScreenPoint = getElementScreenPoint(driver, loginButton);

        // 4. 创建Robot对象
        Robot robot = new Robot();

        // 5. 获取当前鼠标位置
        java.awt.Point currentPos = MouseInfo.getPointerInfo().getLocation();

        // 6. 生成人类化移动路径
        Point2D[] path = generateHumanPath(
            currentPos.getX(), currentPos.getY(),
            elementScreenPoint.getX(), elementScreenPoint.getY(),
            3  // 曲线控制点数量
        );

        // 7. 执行鼠标移动
        for (Point2D p : path) {
            robot.mouseMove((int)p.getX(), (int)p.getY());
            humanDelay(50, 100);  // 随机延迟50-150ms
        }

        // 8. 添加点击前随机延迟
        humanDelay(200, 300);

        // 9. 执行物理点击
        robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
        humanDelay(50, 80);  // 按下保持时间
        robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);

    }

    // 获取元素屏幕绝对坐标
    private static Point getElementScreenPoint(WebDriver driver, WebElement element) {
        // 获取元素在页面中的位置
        Point elementLocation = element.getLocation();
        Dimension elementSize = element.getSize();

        // 计算元素中心点
        int centerX = elementLocation.getX() + elementSize.getWidth() / 2;
        int centerY = elementLocation.getY() + elementSize.getHeight() / 2;

        // 转换为屏幕坐标
        Point windowRect = driver.manage().window().getPosition();
        return new Point(
            windowRect.x + centerX,
            windowRect.y + centerY
        );
    }

    // 生成贝塞尔曲线路径（模拟人类移动）
    private static Point2D[] generateHumanPath(double startX, double startY,
                                             double endX, double endY,
                                             int controlPoints) {
        Point2D[] path = new Point2D[20];  // 路径点数量
        Point2D[] controls = new Point2D[controlPoints];

        // 随机生成控制点
        for (int i=0; i<controlPoints; i++) {
            double progress = (i+1.0)/(controlPoints+1.0);
            double x = startX + (endX - startX)*progress
                      + rand.nextGaussian()*(endX - startX)*0.2;
            double y = startY + (endY - startY)*progress
                      + rand.nextGaussian()*(endY - startY)*0.2;
            controls[i] = new Point2D.Double(x, y);
        }

        // 计算贝塞尔曲线路径
        for (int i=0; i<path.length; i++) {
            double t = i / (double)(path.length - 1);
            path[i] = bezierPoint(t, startX, startY, controls, endX, endY);
        }
        return path;
    }

    // 贝塞尔曲线计算
    private static Point2D bezierPoint(double t, double startX, double startY,
                                      Point2D[] controls, double endX, double endY) {
        int n = controls.length + 1;
        double x = startX * Math.pow(1-t, n+1);
        double y = startY * Math.pow(1-t, n+1);

        for (int i=0; i<=n; i++) {
            double weight = binomialCoeff(n, i) * Math.pow(t, i) * Math.pow(1-t, n-i);
            if (i == 0) {
                x += startX * weight;
                y += startY * weight;
            } else if (i == n) {
                x += endX * weight;
                y += endY * weight;
            } else {
                x += controls[i-1].getX() * weight;
                y += controls[i-1].getY() * weight;
            }
        }
        return new Point2D.Double(x, y);
    }

    // 二项式系数计算
    private static long binomialCoeff(int n, int k) {
        if (k == 0 || k == n) return 1;
        return binomialCoeff(n-1, k-1) + binomialCoeff(n-1, k);
    }

    // 人类化随机延迟
    private static void humanDelay(int minMs, int maxMs) throws InterruptedException {
        Thread.sleep(rand.nextInt(maxMs - minMs + 1) + minMs);
    }
}