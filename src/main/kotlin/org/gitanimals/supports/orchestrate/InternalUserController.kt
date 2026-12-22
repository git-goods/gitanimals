package org.gitanimals.supports.orchestrate

import org.gitanimals.core.auth.UserEntryPoint
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*

@RestController
class InternalUserController(
    private val deleteUserFacade: DeleteUserFacade,
) {

    @ResponseStatus(HttpStatus.OK)
    @DeleteMapping("/internals/users/{user-id}")
    fun deleteUser(
        @PathVariable("user-id") userId: Long,
        @RequestParam("username") username: String,
        @RequestParam("entry-point") entryPoint: UserEntryPoint,
        @RequestParam("authentication-id") authenticationId: String,
    ) {
        deleteUserFacade.deleteUser(
            userId = userId,
            username = username,
            entryPoint = entryPoint,
            authenticationId = authenticationId,
        )
    }
}
