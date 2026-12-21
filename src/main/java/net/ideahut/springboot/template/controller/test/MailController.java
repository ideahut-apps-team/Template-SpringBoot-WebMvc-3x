package net.ideahut.springboot.template.controller.test;


import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import jakarta.mail.internet.InternetAddress;
import lombok.Getter;
import lombok.Setter;
import net.ideahut.springboot.annotation.Public;
import net.ideahut.springboot.helper.ErrorHelper;
import net.ideahut.springboot.helper.ObjectHelper;
import net.ideahut.springboot.helper.StringHelper;
import net.ideahut.springboot.mail.MailHandler;
import net.ideahut.springboot.mail.MailObject;
import net.ideahut.springboot.mail.MailObject.Attachment;
import net.ideahut.springboot.object.Result;

/*
 * Contoh penggunaan MailHandler
 */
@Public
@ComponentScan
@RestController
@RequestMapping("/test/mail")
class MailController {

	private final MailHandler mailHandler;
	
	@Autowired
	MailController(
		MailHandler mailHandler	
	) {
		this.mailHandler = mailHandler;
	}
	
	@Setter
	@Getter
	static class Form {
		private String from;
		private List<String> to;
		private List<String> cc;
		private List<String> bcc;
		private String subject;
		private String content;
		private MultipartFile attachment;
	}
	
	@PostMapping("/send/sync")
	public Result sendSync(@ModelAttribute Form form) throws Exception {
		return sendMail(form, false);
	}
	
	@PostMapping("/send/async")
	public Result sendAsync(@ModelAttribute Form form) throws Exception {
		return sendMail(form, true);
	}
	
	private InternetAddress toInternetAddress(
		String address, 
		String personal
	) {
		try {
			return new InternetAddress(address, personal);
		} catch (Exception e) {
			throw ErrorHelper.exception(e);
		}
	}
	
	private MailObject createMail(Form form) {
		MailObject mail = new MailObject();
		mail.setSubject(!StringHelper.isBlank(form.getSubject()) ? form.getSubject() : "Test-Mail");
		mail.setHtmlText(!StringHelper.isBlank(form.getContent()) ? form.getContent() : "Ini adalah contoh email");
		if (!StringHelper.isBlank(form.getFrom())) {
			mail.setFrom(toInternetAddress(form.getFrom(), form.getFrom()));
		}
		if (form.getTo() != null && !form.getTo().isEmpty()) {
			List<InternetAddress> lto = ObjectHelper.collectList(
				form.getTo()
				.stream()
				.filter(email -> !StringHelper.isBlank(email))
				.map(email -> toInternetAddress(email, email))
			);
			mail.setTo(lto.toArray(new InternetAddress[0]));
		}
		if (form.getCc() != null && !form.getCc().isEmpty()) {
			List<InternetAddress> lcc = ObjectHelper.collectList(
				form.getCc()
				.stream()
				.filter(email -> !StringHelper.isBlank(email))
				.map(email -> toInternetAddress(email, email))
			);
			mail.setCc(lcc.toArray(new InternetAddress[0]));
		}
		if (form.getBcc() != null && !form.getBcc().isEmpty()) {
			List<InternetAddress> lbcc = ObjectHelper.collectList(
				form.getBcc()
				.stream()
				.filter(email -> !StringHelper.isBlank(email))
				.map(email -> toInternetAddress(email, email))
			);
			mail.setBcc(lbcc.toArray(new InternetAddress[0]));
		}
		return mail;
	}
	
	private Result sendMail(Form form, boolean async) throws Exception {
		MailObject mail = createMail(form);
		if (form.getAttachment() != null) {
			Attachment attachment = Attachment.of("Attachment", form.getAttachment().getBytes(), form.getAttachment().getContentType());
			 mail
	        .setMultipart(true)
	        .setAttachment(attachment);
			 mailHandler.send(mail, async);
			return Result.success()
			.setInfo("name", form.getAttachment().getName())
			.setInfo("fileName", form.getAttachment().getOriginalFilename())
			.setInfo("contentType", form.getAttachment().getContentType())
			.setInfo("contentLength", form.getAttachment().getSize());
		}
		mailHandler.send(mail, async);
		return Result.success();
	}
	
}
