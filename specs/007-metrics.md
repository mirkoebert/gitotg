## Feature: Metrics page showing metrics 'average strokes', 'average strokes per par 3', 'average strokes per par 4', 'average strokes per par 5'

### Goal
Add following metrics to page 'Metrics'
- 'average strokes per round' of home course of this user
- 'average strokes per par 3 holes' over all played rounds of this user
- 'average strokes per par 4 holes' over all played rounds of this user
- 'average strokes per par 5 holes' over all played rounds of this user


## Implementation details
- all these metrics are calculated with a sliding window
- the sliding window is: 
  - time ranges 'last year' and 'last two years'
    - last 10 played rounds before end of the month also if these 10 rounds are before this month
    - each month gets a data point
  - range 'All'
    - all played round of year for time
    - each year gets a data point
    - if there are less then 10 rounds in that year, use last 10 rounds also if these rounds are before this year
- if there are less then 10 played rounds of this user, then return null
- these metrics type is Float
- Extend Legend on page 'Metrics'
  - target group 'all'
  - no further description




## Technical notes
Affected files
src/main/resources/templates/gmetric/index.html

endpoints
URL: /gmetric
