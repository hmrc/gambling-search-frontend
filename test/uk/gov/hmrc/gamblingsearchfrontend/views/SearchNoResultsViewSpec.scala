/*
 * Copyright 2026 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package uk.gov.hmrc.gamblingsearchfrontend.views

import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import org.scalatestplus.play.guice.GuiceOneAppPerSuite
import play.api.i18n.{Messages, MessagesApi}
import play.api.mvc.Request
import play.api.test.FakeRequest
import play.twirl.api.Html
import uk.gov.hmrc.gamblingsearchfrontend.controllers.routes
import uk.gov.hmrc.gamblingsearchfrontend.views.html.SearchNoResultsView

class SearchNoResultsViewSpec extends AnyFreeSpec with Matchers with GuiceOneAppPerSuite {

  implicit val request: Request[?] = FakeRequest()
  implicit val messages: Messages  = app.injector.instanceOf[MessagesApi].preferred(request)

  private val view = app.injector.instanceOf[SearchNoResultsView]

  private def parse(html: Html): Document = Jsoup.parse(html.body)

  "SearchNoResultsView" - {

    "when showing the no results page" - {
      val page = parse(view("SW1A 1AA"))

      "must render the correct title and heading" in {
        page.title mustBe "No results found - Machine Games Duty register - GOV.UK"
        page.select("h1").text mustBe "No results found"
      }

      "must display the searched postcode" in {
        page.select("p.govuk-body").eachText must contain(
          "There are no businesses found for \"SW1A 1AA\"."
        )
      }

      "must render the postcode guidance text" in {
        page.select("p.govuk-body").eachText must contain(
          "You can try checking the postcode."
        )

        page.select("ul.govuk-list--bullet li").size mustBe 0
      }

      "must render the Back link outside the main content" in {
        val backLink = page.select(".govuk-back-link")

        backLink.size mustBe 1
        backLink.text mustBe "Back"
        backLink.attr("href") mustBe routes.SearchForRegisteredBusinessController.onPageLoad.url

        page.select("main#main-content .govuk-back-link").size mustBe 0
      }

      "must render the Search again link" in {
        val searchAgain = page
          .select("a.govuk-link")
          .stream()
          .filter(_.text() == "Search again")
          .findFirst()
          .orElseThrow()

        searchAgain.attr("href") mustBe routes.SearchForRegisteredBusinessController.onPageLoad.url
      }

      "must render the English/Welsh language toggle" in {
        page.select(".hmrc-service-navigation-language-select").size mustBe 1
      }

      "must render the Contact HMRC paragraph and link" in {

        val contactLink = page
          .select("a.govuk-link")
          .stream()
          .filter(_.text() == "contact HMRC (opens in new tab)")
          .findFirst()
          .orElseThrow()

        page.select("p.govuk-body").text must include(
          "If you are searching for a non-UK postcode, you should contact HMRC (opens in new tab) for their details."
        )

        println(s"Message value: ${messages("searchNoResults.contactHmrc")}")
        println(s"Rendered links: ${page.select("a.govuk-link").eachText}")

        contactLink.attr("target") mustBe "_blank"
        contactLink.attr("rel") must include("noopener")
        contactLink.attr("rel") must include("noreferrer")

        // TODO: Add the Contact HMRC href once the correct URL is confirmed.

      }
    }
  }
}
