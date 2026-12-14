package com.didian;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication; import org.springframework.boot.autoconfigure.SpringBootApplication; import org.springframework.scheduling.annotation.EnableScheduling;
@SpringBootApplication @EnableScheduling @MapperScan("com.didian")
public class DidianApplication { public static void main(String[] a){ SpringApplication.run(DidianApplication.class,a);} }
