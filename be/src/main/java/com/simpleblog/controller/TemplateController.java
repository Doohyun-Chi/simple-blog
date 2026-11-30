package com.simpleblog.controller;

import com.simpleblog.dto.TemplateInput;
import com.simpleblog.dto.TemplateList;
import com.simpleblog.dto.TemplatePost;
import com.simpleblog.dto.TemplatePostInput;
import com.simpleblog.dto.TemplateSummary;
import com.simpleblog.dto.TemplateUpdate;
import com.simpleblog.service.TemplateService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The templates of be/apispec.yaml. A template's content is read and changed with the post endpoints. */
@RestController
@RequestMapping("/public/api/v1/templates")
public class TemplateController {

	private final TemplateService templateService;

	public TemplateController(TemplateService templateService) {
		this.templateService = templateService;
	}

	@GetMapping
	public TemplateList listOfTemplates() {
		return this.templateService.listOfTemplates();
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public TemplateSummary createTemplate(@RequestBody TemplateInput input) {
		return this.templateService.createTemplate(input);
	}

	@PutMapping("/{slug}")
	public TemplateSummary updateTemplate(@PathVariable String slug, @RequestBody TemplateUpdate update) {
		return this.templateService.updateTemplate(slug, update);
	}

	@PostMapping("/{slug}/post")
	@ResponseStatus(HttpStatus.CREATED)
	public TemplatePost createPostOf(@PathVariable String slug, @RequestBody TemplatePostInput input) {
		return this.templateService.createPostOf(slug, input);
	}

}
