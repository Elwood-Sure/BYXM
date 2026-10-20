package com.strayanimal.common;

import com.strayanimal.common.constant.ErrorCode;
import com.strayanimal.config.MailProperties;
import com.strayanimal.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.util.Properties;

/**
 * 邮箱验证码发送（SMTP，兼容 QQ 邮箱 SSL 465）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final MailProperties mailProperties;

    /**
     * 发送验证码邮件。
     *
     * @param to  收件邮箱
     * @param code 验证码
     */
    public void sendVerificationCode(String to, String code) {
        if (!StringUtils.hasText(mailProperties.getUsername())
                || !StringUtils.hasText(mailProperties.getPassword())) {
            throw new BusinessException(ErrorCode.SERVER_ERROR, "邮箱通道未配置：请设置 SMTP 账号与授权码");
        }

        Properties props = new Properties();
        props.put("mail.smtp.host", mailProperties.getHost());
        props.put("mail.smtp.port", String.valueOf(mailProperties.getPort()));
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.ssl.enable", "true");
        props.put("mail.smtp.ssl.trust", mailProperties.getHost());

        Session session = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(mailProperties.getUsername(), mailProperties.getPassword());
            }
        });
        session.setDebug(false);

        try {
            MimeMessage message = new MimeMessage(session);
            String fromName = StringUtils.hasText(mailProperties.getFromName())
                    ? mailProperties.getFromName() : "流浪动物救助领养平台";
            message.setFrom(new InternetAddress(mailProperties.getUsername(), fromName, "UTF-8"));
            message.setRecipient(Message.RecipientType.TO, new InternetAddress(to));
            message.setSubject("【" + fromName + "】邮箱验证码");
            String html = "<div style=\"font-family:sans-serif;font-size:14px;line-height:1.8\">"
                    + "<p>您好，您正在注册/找回密码，验证码为：</p>"
                    + "<p style=\"font-size:22px;font-weight:bold;letter-spacing:2px;color:#409eff\">" + code + "</p>"
                    + "<p>5 分钟内有效，请勿泄露给他人。</p>"
                    + "<p style=\"color:#909399\">若非本人操作，请忽略本邮件。</p>"
                    + "</div>";
            message.setContent(html, "text/html;charset=UTF-8");
            Transport.send(message);
            log.info("验证码邮件发送成功: to={}", to);
        } catch (Exception e) {
            log.error("验证码邮件发送失败: to={}", to, e);
            throw new BusinessException(ErrorCode.SERVER_ERROR, "邮件发送失败：" + e.getMessage());
        }
    }
}
