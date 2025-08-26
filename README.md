# CB-Monitor Application

## 项目概述

CB-Monitor 是一个基于 Spring Boot 的自动化监控应用程序，主要用于模拟操作 CargoBoard 网站进行报价查询和地址检索。该应用通过 Selenium WebDriver 控制 Chrome 浏览器，实现自动化的货物运输报价功能。

## 技术栈

- **Java 21**: 主要编程语言
- **Spring Boot 3.4.4**: 应用框架
- **Selenium WebDriver**: 浏览器自动化工具
- **Chrome DevTools**: 网络请求监听和响应捕获
- **Hutool**: Java 工具库
- **Lombok**: 简化 Java 代码
- **JUnit 5**: 单元测试框架

## 核心功能

### 1. 自动化报价查询
- 支持 LTL (Less Than Truckload) 和 FTL (Full Truckload) 货物类型
- 自动填写发货地和收货地信息
- 自动填写货物详细信息（尺寸、重量、数量等）
- 模拟人类点击行为进行操作
- 捕获并返回报价结果

### 2. 地址自动补全
- 根据输入的关键字自动检索地址
- 返回匹配的地址列表

### 3. 浏览器自动化管理
- 自动启动和管理 Chrome 浏览器实例
- 定时刷新页面保持会话活跃
- 自动处理人机验证
- 页面元素智能等待和定位

## 项目结构

```
src/
├── main/
│   ├── java/com/example/cbmonitor/
│   │   ├── CbMonitorApplication.java          # 应用启动类
│   │   ├── controller/                       # 控制器层
│   │   │   ├── CBController.java             # 主要接口控制器
│   │   │   └── vo/QuoteSaveVo.java           # 请求数据传输对象
│   │   └── util/                             # 工具类
│   │       ├── cbMonitor.java                # 核心监控逻辑
│   │       └── HumanLikeClickDemo.java       # 人类化点击模拟
│   └── resources/
│       └── application.yml                   # 应用配置文件
└── test/
    └── java/com/example/cbmonitor/
        └── CbMonitorApplicationTests.java    # 测试类
```


## API 接口

### 1. 启动报价查询
```
POST /cb/start
```


请求体示例：
```json
{
  "collectionCountryCode": "DE",
  "collectionPlaceTitle": "Hamburg",
  "deliveryCountryCode": "DE",
  "deliveryPlaceTitle": "Berlin",
  "shippingType": "LTL",
  "cargoInfo": {
    "ltl": [
      {
        "packagingWeight": 300,
        "packagingCount": 1,
        "packagingLength": 120,
        "packagingWidth": 80,
        "packagingHeight": 100
      }
    ]
  }
}
```


### 2. 地址检索
```
GET /cb/location?location={keyword}&pos={position}
```


参数：
- [location](file:///Users/omochi/Data/project/CB-monitor/src/main/java/com/example/cbmonitor/util/cbMonitor.java#L319-L348): 地址关键字
- `pos`: 位置类型 (1=发货地, 2=收货地)

## 配置说明

在 [application.yml](file:///Users/omochi/Data/project/CB-monitor/src/main/resources/application.yml) 中配置：

```yaml
server:
  port: 48091  # 应用端口

chrome:
  path: /Applications/Chrome3.app/Contents/MacOS/Google Chrome  # Chrome浏览器路径
  driver: /Users/omochi/.bash_profile_d/chromedriver           # ChromeDriver路径
  userDir: /Applications/Chrome3.app/userDir                   # 用户数据目录
```


## 快速开始

### 环境要求
- Java 21
- Chrome 浏览器
- ChromeDriver (与Chrome版本匹配)
- Maven 3.6+

### 构建项目
```bash
./mvnw clean install
```


### 运行应用
```bash
./mvnw spring-boot:run
```


或者打包后运行:
```bash
./mvnw package
java -jar target/CB-monitor-0.0.1-SNAPSHOT.jar
```


## 测试

运行测试:
```bash
./mvnw test
```


## 特色功能

### 1. 人类化操作模拟
- 贝塞尔曲线鼠标移动轨迹
- 随机延迟模拟人类操作节奏
- 物理鼠标点击模拟

### 2. 网络请求监听
- 通过 Chrome DevTools 监听特定 API 响应
- 精准捕获报价和地址查询结果

### 3. 自动化维护
- 定时刷新页面防止会话过期
- 异常自动恢复机制
- 智能页面导航管理

## 注意事项

1. 需要预先安装与项目配置匹配的 Chrome 浏览器和 ChromeDriver
2. 首次运行需要手动登录 CargoBoard 账户并保存在用户数据目录中
3. 项目使用特定端口(9222)进行浏览器调试，请确保端口未被占用
4. 应用运行时会保持一个 Chrome 浏览器实例常驻内存

## 许可证

仅供学习研究，不可用于非法用途。
如有其他问题，请联系QQ229161791