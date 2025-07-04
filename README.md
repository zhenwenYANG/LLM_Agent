# LLM NLP Service - 大模型后端服务

## 📝 项目简介

LLM NLP Service 是江苏正方交通科技大模型项目的后端服务系统。该系统为公司的大模型应用提供全面的API服务支持，包括模型管理、知识配置、API文档管理等核心功能，为大模型的应用和集成提供稳定可靠的后端支撑。

## ✨ 功能特性

### 🎯 核心服务
- **大模型API服务** - 为前端和其他系统提供大模型相关的API接口
- **模型管理** - 管理和配置各种NLP模型
- **知识配置管理** - 管理大模型的知识库配置和密钥
- **API文档管理** - 内部API接口的文档化和管理
- **统一响应处理** - 标准化的API响应格式

### 🛠️ 功能模块

#### 1. **NLP模型管理**
- 模型信息查询
- 模型配置管理
- 模型状态监控

#### 2. **知识配置管理**
- 获取NLP知识配置
- 密钥管理和解密功能
- 配置参数管理

#### 3. **API文档管理**
- API接口信息存储和管理
- 接口返回字段的业务描述
- URL唯一性校验
- 批量字段描述操作
- API信息的完整CRUD操作

#### 4. **基础服务**
- 统一异常处理
- AES加密/解密工具
- 数据库连接池管理
- 配置文件管理

## 🔧 技术栈

- **Java 8**
- **Spring Boot 2.7.0** - Web框架
- **MyBatis 2.2.2** - 数据持久化
- **MySQL 8.0.28** - 数据库
- **HikariCP** - 数据库连接池
- **Lombok** - 简化Java代码
- **Maven** - 项目构建工具

## 🗄️ 数据库设计

### 主要数据表

#### nlp_model (NLP模型表)
| 字段名 | 类型 | 说明 |
|--------|------|------|
| id | BIGINT | 主键，自增 |
| model_name | VARCHAR(200) | 模型名称 |
| model_type | VARCHAR(100) | 模型类型 |
| model_config | TEXT | 模型配置信息 |
| create_time | DATETIME | 创建时间 |
| update_time | DATETIME | 更新时间 |

#### nlp_knowledge_config (知识配置表)
| 字段名 | 类型 | 说明 |
|--------|------|------|
| id | BIGINT | 主键，自增 |
| config_key | VARCHAR(100) | 配置键 |
| config_value | TEXT | 配置值（加密） |
| description | VARCHAR(500) | 配置描述 |
| create_time | DATETIME | 创建时间 |
| update_time | DATETIME | 更新时间 |

#### nlp_api_info (API信息表)
| 字段名 | 类型 | 说明 |
|--------|------|------|
| id | BIGINT | 主键，自增 |
| api_name | VARCHAR(200) | API名称 |
| request_url | VARCHAR(500) | 请求URL（唯一） |
| request_method | VARCHAR(10) | 请求方式（GET/POST） |
| request_body | TEXT | 请求体（JSON格式） |
| create_time | DATETIME | 创建时间 |
| update_time | DATETIME | 更新时间 |

#### nlp_api_field_description (字段描述表)
| 字段名 | 类型 | 说明 |
|--------|------|------|
| id | BIGINT | 主键，自增 |
| api_id | BIGINT | API ID，外键 |
| field_name | VARCHAR(100) | 字段名称 |
| field_path | VARCHAR(500) | 字段路径（如：data.userInfo.userName） |
| field_description | TEXT | 字段描述 |
| create_time | DATETIME | 创建时间 |
| update_time | DATETIME | 更新时间 |

## 🚀 快速开始

### 环境要求
- JDK 1.8+
- Maven 3.6+
- MySQL 8.0+

### 安装步骤

1. **克隆项目**
   ```bash
   git clone <repository-url>
   cd llm-nlp-service
   ```

2. **配置数据库**
   ```bash
   # 创建数据库
   mysql -u root -p
   CREATE DATABASE xiaozhi;
   
   # 导入数据库结构
   mysql -u root -p xiaozhi < database.sql
   ```

3. **修改配置**
   ```yaml
   # src/main/resources/application.yml
   spring:
     datasource:
       url: jdbc:mysql://localhost:3306/xiaozhi?useSSL=false&serverTimezone=UTC
       username: your_username
       password: your_password
   ```

4. **编译运行**
   ```bash
   # 编译项目
   mvn clean compile
   
   # 运行项目
   mvn spring-boot:run
   ```

5. **访问应用**
   ```
   应用将在 http://localhost:8033 启动
   ```

## 📚 API文档

### 知识配置管理

#### 获取知识配置
```http
GET /api/knowledge-config
```

**响应示例：**
```json
{
  "code": 200,
  "data": {
    "id": 1,
    "configKey": "api_key",
    "configValue": "decrypted_value",
    "description": "API密钥配置",
    "createTime": "2024-01-01 12:00:00",
    "updateTime": "2024-01-01 12:00:00"
  },
  "message": "获取知识配置成功",
  "timestamp": "2024-01-01 12:00:00"
}
```

### API文档管理

#### 创建API信息
```http
POST /api/info
Content-Type: application/json

{
  "apiName": "用户登录接口",
  "requestUrl": "/user/login",
  "requestMethod": "POST",
  "requestBody": "{\"username\":\"admin\",\"password\":\"123456\"}"
}
```

#### 同时创建API和字段描述
```http
POST /api/info/addApiAndDescription
Content-Type: application/json

{
  "apiName": "获取用户信息",
  "requestUrl": "/user/info",
  "requestMethod": "GET",
  "requestBody": "",
  "fieldDescriptions": [
    {
      "fieldName": "userId",
      "fieldPath": "data.userId",
      "fieldDescription": "用户唯一标识ID"
    },
    {
      "fieldName": "userName",
      "fieldPath": "data.userInfo.userName",
      "fieldDescription": "用户姓名"
    }
  ]
}
```

#### 获取API详细信息
```http
GET /api/info/{id}/detail
```

#### 分页查询API列表
```http
GET /api/info/page?page=1&size=10
```

### 字段描述管理

#### 批量更新字段描述
```http
PUT /api/field-description/api/{apiId}/updateAll
Content-Type: application/json

{
  "fieldDescriptions": [
    {
      "fieldName": "userId",
      "fieldPath": "data.userId",
      "fieldDescription": "更新后的用户ID描述"
    }
  ]
}
```

## 🏗️ 项目结构

```
src/main/java/com/llm/nlp/
├── Application.java                    # 启动类
├── common/
│   └── ApiResult.java                  # 统一返回结果
├── controller/                         # 控制器层
│   ├── NlpModelController.java         # NLP模型控制器
│   ├── NlpKnowledgeConfigController.java  # 知识配置控制器
│   ├── ApiInfoController.java          # API信息控制器
│   └── ApiFieldDescriptionController.java # 字段描述控制器
├── dto/                               # 数据传输对象
│   ├── ApiInfoDetailDto.java          # API详细信息DTO
│   ├── ApiInfoWithDescriptionsDto.java # 创建API+描述DTO
│   └── UpdateFieldDescriptionsDto.java # 更新字段描述DTO
├── entity/                            # 实体类
│   ├── NlpModel.java                  # NLP模型实体
│   ├── NlpKnowledgeConfig.java        # 知识配置实体
│   ├── ApiInfo.java                   # API信息实体
│   └── ApiFieldDescription.java       # 字段描述实体
├── mapper/                            # 数据访问层
│   ├── NlpModelMapper.java            # NLP模型Mapper
│   ├── NlpKnowledgeConfigMapper.java  # 知识配置Mapper
│   ├── ApiInfoMapper.java             # API信息Mapper
│   └── ApiFieldDescriptionMapper.java # 字段描述Mapper
├── service/                           # 业务逻辑层
│   ├── NlpModelService.java           # NLP模型服务接口
│   ├── NlpKnowledgeConfigService.java # 知识配置服务接口
│   ├── ApiInfoService.java            # API信息服务接口
│   ├── ApiFieldDescriptionService.java # 字段描述服务接口
│   └── impl/                          # 服务实现
│       ├── NlpModelServiceImpl.java
│       ├── NlpKnowledgeConfigServiceImpl.java
│       ├── ApiInfoServiceImpl.java
│       └── ApiFieldDescriptionServiceImpl.java
└── util/
    └── AESUtil.java                   # AES加密工具类

src/main/resources/
├── application.yml                    # 应用配置
└── mapper/                           # MyBatis XML配置
    ├── NlpModelMapper.xml
    ├── NlpKnowledgeConfigMapper.xml
    ├── ApiInfoMapper.xml
    └── ApiFieldDescriptionMapper.xml
```

## 🔍 开发指南

### 架构设计
- **分层架构** - Controller -> Service -> Mapper 三层架构
- **统一响应** - 使用ApiResult统一包装所有API响应
- **配置管理** - 集中化的配置文件管理
- **安全性** - AES加密保护敏感配置信息

### 代码规范
- 使用Lombok简化实体类代码
- 统一使用ApiResult包装返回结果
- 事务注解保证数据一致性
- 异常处理统一返回错误信息

### 关键特性
- **加密解密** - 敏感配置信息的AES加密存储
- **连接池管理** - HikariCP高性能数据库连接池
- **URL唯一性校验** - API管理中防止重复录入
- **字段路径概念** - 使用点分隔符定位JSON字段路径

### 数据库连接池配置
```yaml
spring:
  datasource:
    hikari:
      connection-timeout: 30000    # 连接超时时间
      maximum-pool-size: 10        # 最大连接池大小
      minimum-idle: 5              # 最小空闲连接数
```

## 📦 部署说明

### Docker部署
```bash
# 构建镜像
docker build -t llm-nlp-service .

# 运行容器
docker run -d -p 8033:8033 --name llm-nlp-service llm-nlp-service
```

### Docker Compose部署
```bash
docker-compose up -d
```

## 📋 版本历史

- **v1.0.0** - 初始版本
  - NLP模型管理功能
  - 知识配置管理功能
  - API文档管理功能
  - 基础工具类和统一响应格式