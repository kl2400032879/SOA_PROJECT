# Architecture

`React -> API Gateway -> Eureka-discovered services -> separate MySQL databases`. Appointment calls Patient and Practitioner through a load-balanced `RestClient` for existence validation.
