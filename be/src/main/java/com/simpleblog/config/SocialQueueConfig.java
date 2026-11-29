package com.simpleblog.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.ProfileCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;
import tools.jackson.databind.json.JsonMapper;

import com.simpleblog.component.InMemorySocialQueue;
import com.simpleblog.component.SocialQueue;
import com.simpleblog.component.SqsSocialQueue;

/**
 * The like queue. With {@code simpleblog.social.queue-url} it is that SQS queue in {@code simpleblog.aws.region}, reached
 * with the AWS profile {@code simpleblog.aws.profile} of ~/.aws when one is set (local), otherwise with the default
 * credentials, the EC2 instance role in production. Without a URL the queue is kept in memory, which loses what is waiting
 * when the server stops.
 */
@Configuration
public class SocialQueueConfig {

	private static final Logger log = LoggerFactory.getLogger(SocialQueueConfig.class);

	private static final long IN_MEMORY_WAIT_MILLIS = 1000;

	@Bean
	public SocialQueue socialQueue(@Value("${simpleblog.social.queue-url:}") String queueUrl,
			@Value("${simpleblog.aws.region:ap-northeast-2}") String region, @Value("${simpleblog.aws.profile:}") String profile,
			JsonMapper json) {
		if (queueUrl.isBlank()) {
			log.warn("No simpleblog.social.queue-url: like requests are queued in memory and lost when the server stops");
			return new InMemorySocialQueue(IN_MEMORY_WAIT_MILLIS);
		}
		SqsClient sqs = SqsClient.builder().region(Region.of(region)).credentialsProvider(credentialsOf(profile)).build();
		return new SqsSocialQueue(sqs, queueUrl, json);
	}

	private static AwsCredentialsProvider credentialsOf(String profile) {
		return profile.isBlank() ? DefaultCredentialsProvider.builder().build() : ProfileCredentialsProvider.create(profile);
	}

}
