package com.ruoyi.mall.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 开启轻量调度（自动收货延迟队列消费）。
 */
@Configuration
@EnableScheduling
public class MallSchedulingConfig {
}
