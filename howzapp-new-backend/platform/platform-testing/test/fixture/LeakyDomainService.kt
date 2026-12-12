package archfixture.domain

import org.springframework.http.HttpStatus

/** Breaks the domain rule on purpose (a domain class using an HTTP type), to prove the rule catches it. */
class LeakyDomainService {
    fun status(): HttpStatus = HttpStatus.OK
}
