<#macro endpoint_macro docsUrl="">
{

  <@lib.endpointInfo
      id = "setBusinessStatus"
      tag = "Task"
      summary = "Set Business Status"
      desc = "Sets, updates or removes the business status of a task. The change is recorded in the
              user operation log.

              Leading and trailing whitespace of the value is removed. A `null`, empty or
              whitespace-only `businessStatus` removes the business status." />

  "parameters" : [

    <@lib.parameter
        name = "id"
        location = "path"
        type = "string"
        required = true
        last = true
        desc = "The id of the task to set the business status for."/>

  ],

  <@lib.requestBody
      mediaType = "application/json"
      dto = "BusinessStatusDto"
      requestDesc = "Provide the business status of the task."
      examples = ['"example-1": {
                     "summary": "Set the business status",
                     "description": "PUT `/task/anId/business-status`",
                     "value": {
                       "businessStatus": "Approved"
                     }
                   }',
                   '"example-2": {
                     "summary": "Remove the business status",
                     "description": "PUT `/task/anId/business-status`",
                     "value": {
                       "businessStatus": null
                     }
                   }'] />

  "responses" : {

    <@lib.response
        code = "204"
        desc = "Request successful." />

    <@lib.response
        code = "400"
        dto = "ExceptionDto"
        desc = "Returned if the request body is missing. See the
                [Introduction](${docsUrl}/reference/rest/overview/#error-handling)
                for the error response format." />

    <@lib.response
        code = "403"
        dto = "AuthorizationExceptionDto"
        desc = "If the authenticated user is unauthorized to update the task. See the
                [Introduction](${docsUrl}/reference/rest/overview/#error-handling)
                for the error response format." />

    <@lib.response
        code = "404"
        dto = "ExceptionDto"
        last = true
        desc = "Returned if the task with the given id does not exist. See the
                [Introduction](${docsUrl}/reference/rest/overview/#error-handling)
                for the error response format." />

  }
}

</#macro>