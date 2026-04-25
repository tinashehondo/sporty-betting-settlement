package com.sporty.betting.settlement.bdd;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sporty.betting.settlement.messaging.rocketmq.BetSettlementConsumer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.client.producer.SendStatus;
import org.apache.rocketmq.common.message.MessageExt;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.messaging.Message;

@TestConfiguration
public class RocketMQTestConfig {

  @Bean
  @Primary
  public RocketMQTemplate rocketMQTemplate(
      BetSettlementConsumer consumer, ObjectMapper objectMapper) {
    return new StubRocketMQTemplate(consumer, objectMapper);
  }

  @Slf4j
  @RequiredArgsConstructor
  static class StubRocketMQTemplate extends RocketMQTemplate {

    private final BetSettlementConsumer consumer;
    private final ObjectMapper objectMapper;

    @Override
    public SendResult syncSend(String destination, Message<?> message) {
      log.info("[stub-rmq] routing message to consumer for destination={}", destination);
      MessageExt messageExt = toMessageExt(destination, message);
      consumer.onMessage(messageExt);
      SendResult result = new SendResult();
      result.setSendStatus(SendStatus.SEND_OK);
      return result;
    }

    private MessageExt toMessageExt(String destination, Message<?> message) {
      try {
        byte[] body = objectMapper.writeValueAsBytes(message.getPayload());
        MessageExt messageExt = new MessageExt();
        messageExt.setTopic(destination);
        messageExt.setBody(body);
        message
            .getHeaders()
            .forEach(
                (key, value) -> {
                  if (value != null) {
                    messageExt.putUserProperty(key, value.toString());
                  }
                });
        return messageExt;
      } catch (JsonProcessingException e) {
        throw new IllegalStateException("Failed to serialise payload for stub RocketMQ", e);
      }
    }
  }
}
