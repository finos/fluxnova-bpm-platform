<#macro dto_macro docsUrl="">
<@lib.dto>

    <@lib.property
        name = "businessStatus"
        type = "string"
        last = true
        desc = "The business status of the task, for example `Approved`, `Rejected`, `IGO` or `NIGO`.
                Leading and trailing whitespace is removed. A `null`, empty or whitespace-only value
                removes the business status." />

</@lib.dto>
</#macro>