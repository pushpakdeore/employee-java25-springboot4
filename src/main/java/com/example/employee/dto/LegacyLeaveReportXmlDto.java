package com.example.employee.dto;

import java.util.ArrayList;
import java.util.List;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import lombok.Data;

@Data
@XmlRootElement(name = "legacyLeaveReport")
@XmlAccessorType(XmlAccessType.FIELD)
public class LegacyLeaveReportXmlDto {

	@XmlElement
	private String generatedAt;

	@XmlElement(name = "leave")
	private List<LegacyLeaveReportItemDto> leaves = new ArrayList<LegacyLeaveReportItemDto>();
}
