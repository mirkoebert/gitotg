## Feature: Metrics page showing metrics 'average strokes', 'average strokes per par 3', 'average strokes per par 4', 'average strokes per par 5'

### Goal
Add following metrics to page 'Metrics'
- 'average strokes' of home course
- 'average strokes per par 3' over all
- 'average strokes per par 4' over all
- 'average strokes per par 5' over all


## Implementation details
- all these metrics are calculated with a sliding window
- the sliding window is: last 10 played rounds for time ranges
- if there are less then 10 played rounds, then return null
- these metrics type is Float
- Extend Legend on page 'Metrics'




## Technical notes
Affected files
src/main/resources/templates/gmetric/index.html

endpoints
URL: /gmetric
