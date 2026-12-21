package org.gitanimals.render.controller

import org.gitanimals.core.ErrorResponse
import org.gitanimals.render.app.GithubRateLimitExceededException
import org.gitanimals.render.app.RecapFacade
import org.gitanimals.render.app.response.RecapResponse
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
class RecapController(
    private val recapFacade: RecapFacade,
) {

    @GetMapping("/users/{username}/recaps/{year}")
    fun getRecap(
        @PathVariable("username") username: String,
        @PathVariable("year") year: Int,
    ): RecapResponse = recapFacade.getRecap(username, year)

    @ExceptionHandler(GithubRateLimitExceededException::class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    fun handleGithubRateLimitExceededException(exception: GithubRateLimitExceededException): ErrorResponse =
        ErrorResponse.from(exception)
}
