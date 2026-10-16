# SSL 证书目录

本目录用于存放 Nginx HTTPS 所需的 SSL 证书文件。

## 文件说明

| 文件名 | 说明 |
|--------|------|
| `fullchain.pem` | 完整证书链（包含域名证书 + 中间证书） |
| `privkey.pem` | 私钥文件 |
| `README.md` | 本说明文件 |

## 生产环境部署

### 方案一：使用 Let's Encrypt 免费证书（推荐）

在服务器上安装 certbot 后执行：

```bash
# Nginx 方式
certbot --nginx -d yourdomain.com -d www.yourdomain.com

# 然后将生成的证书复制或软链到本目录
# 通常在 /etc/letsencrypt/live/yourdomain.com/
cp /etc/letsencrypt/live/yourdomain.com/fullchain.pem ./ssl/
cp /etc/letsencrypt/live/yourdomain.com/privkey.pem ./ssl/
```

### 方案二：购买商业证书

将证书服务商提供的证书文件重命名为：
- 证书 → `fullchain.pem`
- 私钥 → `privkey.pem`

放入本目录即可。

## 开发/测试环境（自签名证书）

### Windows PowerShell 生成自签名证书

```powershell
# 生成自签名证书（有效期 365 天）
$cert = New-SelfSignedCertificate `
    -Subject "CN=localhost" `
    -DnsName "localhost", "127.0.0.1" `
    -CertStoreLocation "Cert:\CurrentUser\My" `
    -NotAfter (Get-Date).AddYears(1)

# 导出 PFX
$pwd = ConvertTo-SecureString "password" -AsPlainText -Force
Export-PfxCertificate -Cert "Cert:\CurrentUser\My\$($cert.Thumbprint)" -FilePath ".\ssl\localhost.pfx" -Password $pwd

# 然后用 openssl 转换为 pem 格式（如果安装了 Git/openssl）
# openssl pkcs12 -in ssl/localhost.pfx -nocerts -out ssl/privkey.pem -nodes
# openssl pkcs12 -in ssl/localhost.pfx -clcerts -nokeys -out ssl/fullchain.pem
```

### 使用 OpenSSL 生成（推荐，如果已安装）

```bash
# 生成私钥
openssl genrsa -out privkey.pem 2048

# 生成自签名证书（有效期 365 天）
openssl req -new -x509 -key privkey.pem -out fullchain.pem -days 365 \
    -subj "/C=CN/ST=Beijing/L=Beijing/O=StrayAnimal/OU=Dev/CN=localhost"
```

## 注意事项

1. **严禁将真实私钥提交到版本库**（`ssl/` 目录已在 `.gitignore` 中忽略）
2. 自签名证书仅用于开发测试，浏览器会提示"不安全"，属正常现象
3. 生产环境请使用受信任的 CA 签发的证书
4. 证书到期前请及时续期
