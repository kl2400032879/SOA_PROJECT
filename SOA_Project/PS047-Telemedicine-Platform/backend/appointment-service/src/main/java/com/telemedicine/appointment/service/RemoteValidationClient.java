package com.telemedicine.appointment.service;
import org.springframework.beans.factory.annotation.Value; import org.springframework.stereotype.Component; import org.springframework.web.client.RestClient;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
@Component
public class RemoteValidationClient {
	private final RestClient restClient;
	private final DiscoveryClient discoveryClient;
	private final String patientServiceUrl;
	private final String practitionerServiceUrl;

	public RemoteValidationClient(
			RestClient.Builder builder,
			DiscoveryClient discoveryClient,
			@Value("${services.patient-service.url}") String patientServiceUrl,
			@Value("${services.practitioner-service.url}") String practitionerServiceUrl) {
		this.restClient = builder.build();
		this.discoveryClient = discoveryClient;
		this.patientServiceUrl = patientServiceUrl;
		this.practitionerServiceUrl = practitionerServiceUrl;
	}

	public boolean exists(String service, Long id) {
		return exists(service, id, null);
	}

	public boolean exists(String service, Long id, String authorization) {
		String resource = service.startsWith("patient") ? "patients/" : "practitioners/";
		try {
			String baseUrl = discoveredUrl(service);
			RestClient.RequestHeadersSpec<?> request = restClient.get()
					.uri(baseUrl + "/api/" + resource + id);
			if (authorization == null) {
				ServletRequestAttributes attributes =
						(ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
				if (attributes != null) {
					authorization = attributes.getRequest().getHeader("Authorization");
				}
			}
			if (authorization != null) {
				request.header("Authorization", authorization);
			}
			return request.retrieve()
					.toBodilessEntity()
					.getStatusCode()
					.is2xxSuccessful();
		} catch (Exception ignored) {
			return false;
		}
	}

	public String profileEmail(String service, Long id, String authorization) {
		String resource = service.startsWith("patient") ? "patients/" : "practitioners/";
		try {
			String baseUrl = discoveredUrl(service);
			var request = restClient.get().uri(baseUrl + "/api/" + resource + id);
			if (authorization != null) request.header("Authorization", authorization);
			var body = request.retrieve().body(java.util.Map.class);
			Object email = body == null ? null : body.get("email");
			return email instanceof String value ? value : null;
		} catch (RuntimeException ex) { return null; }
	}

	public String profileName(String service, Long id, String authorization) {
		String resource = service.startsWith("patient") ? "patients/" : "practitioners/";
		try {
			var request = restClient.get().uri(discoveredUrl(service) + "/api/" + resource + id);
			if (authorization != null) request.header("Authorization", authorization);
			var body = request.retrieve().body(java.util.Map.class);
			Object name = body == null ? null : body.get("fullName");
			if (!(name instanceof String)) name = body == null ? null : body.get("name");
			return name instanceof String value ? value : null;
		} catch (RuntimeException ex) { return null; }
	}

	private String discoveredUrl(String service) {
		String serviceId = service.startsWith("patient") ? "PATIENT-SERVICE" : "PRACTITIONER-SERVICE";
		ServiceInstance instance = discoveryClient.getInstances(serviceId).stream().findFirst().orElse(null);
		if (instance != null) {
			return instance.getUri().toString();
		}
		return service.startsWith("patient") ? patientServiceUrl : practitionerServiceUrl;
	}
}
