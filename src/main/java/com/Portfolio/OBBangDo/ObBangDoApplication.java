package com.Portfolio.OBBangDo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// C·D 코드는 com.project.bbang 패키지에 그대로 둠 (팀원이 계속 고쳐서 보내도 합치기 쉽게)
// scanBasePackages      : @Service, @Controller 같은 부품을 두 패키지 모두에서 찾기
// AutoConfigurationPackage : @Entity, Repository 도 두 패키지 모두에서 찾기
@SpringBootApplication(scanBasePackages = {"com.Portfolio.OBBangDo", "com.project.bbang"})
@AutoConfigurationPackage(basePackages = {"com.Portfolio.OBBangDo", "com.project.bbang"})
public class ObBangDoApplication {

	public static void main(String[] args) {
		SpringApplication.run(ObBangDoApplication.class, args);
	}

}
