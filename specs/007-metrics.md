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
  - last 10 played rounds for time ranges 'last year' and 'last two years'
  - all played round of year for time range 'All'
- if there are less then 10 played rounds of this user, then return null
- these metrics type is Float
- Extend Legend on page 'Metrics', target group 'all'




## Technical notes
Affected files
src/main/resources/templates/gmetric/index.html

endpoints
URL: /gmetric
