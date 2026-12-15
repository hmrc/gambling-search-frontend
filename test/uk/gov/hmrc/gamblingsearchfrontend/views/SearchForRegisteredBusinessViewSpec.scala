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
import uk.gov.hmrc.gamblingsearchfrontend.forms.PostcodeFormProvider
import uk.gov.hmrc.gamblingsearchfrontend.models.{PaginationParams, RegisteredBusiness}
import uk.gov.hmrc.gamblingsearchfrontend.views.html.SearchForRegisteredBusinessView

class SearchForRegisteredBusinessViewSpec extends AnyFreeSpec with Matchers with GuiceOneAppPerSuite {

  implicit val request: Request[?] = FakeRequest()
  implicit val messages: Messages  = app.injector.instanceOf[MessagesApi].preferred(request)

  private val view = app.injector.instanceOf[SearchForRegisteredBusinessView]
  private val form = new PostcodeFormProvider()()

  private val results = Seq(
    RegisteredBusiness("Business business", "123 Goodge street, Glasgow, G5 8NP"),
    RegisteredBusiness("Gambling 232", "31 Broad Street, Glasgow, G5 8NP")
  )

  private def parse(html: Html): Document = Jsoup.parse(html.body)

  "SearchForRegisteredBusinessView" - {

    "when showing the initial search page" - {
      val page = parse(view(form))

      "must render the correct title and heading" in {
        page.title mustBe "Search for a Machine Games Duty registered business - Machine Games Duty register - GOV.UK"
        page.select("h1").text mustBe "Search for a Machine Games Duty registered business"
      }

      "must render the guidance text and bullet points" in {
        page.select("p.govuk-body").eachText must contain allOf (
          "Enter the postcode of the business you want to find.",
          "If the business:"
        )
        page.select("ul.govuk-list--bullet li").eachText.toArray mustBe Array(
          "has a licence or permit, enter the postcode of the main address.",
          "does not have a licence or permit, enter the postcode of the individual premises."
        )
      }

      "must render the postcode input, label and search button inside a form posting to onSubmit" in {
        val formEl = page.select("form")

        formEl.attr("method") mustBe "POST"
        formEl.attr("action") mustBe routes.SearchForRegisteredBusinessController.onSubmit.url
        formEl.attr("autocomplete") mustBe "off"
        page.select("input#value").hasAttr("autocomplete") mustBe false
        page.select("label[for=value]").text mustBe "Enter a postcode"
        page.select("label[for=value]").hasClass("govuk-label--m") mustBe true
        page.select("input#value").hasClass("govuk-input--width-10") mustBe true
        page.select("button.govuk-button").text mustBe "Search"
      }

      "must not render results, errors or a back link" in {
        page.select("table").size mustBe 0
        page.select(".govuk-error-summary").size mustBe 0
        page.select(".govuk-back-link").size mustBe 0
      }

      "must render the English/Welsh language toggle" in {
        page.select(".hmrc-service-navigation-language-select").size mustBe 1
      }
    }

    "when showing results" - {
      val page = parse(view(form.fill("G5 8NP"), results, PaginationParams(2, 10, 1)))

      "must render the results heading, table headers and one row per business" in {
        val rows = page.select("table tbody tr")

        page.select("h2.govuk-heading-m").text mustBe "Registered businesses"
        page.select("table thead th").eachText.toArray mustBe Array("Business name", "Address")
        rows.size mustBe 2
        rows.get(0).select("td").eachText.toArray mustBe Array(
          "Business business",
          "123 Goodge street, Glasgow, G5 8NP"
        )
        rows.get(1).select("td").eachText.toArray mustBe Array("Gambling 232", "31 Broad Street, Glasgow, G5 8NP")
      }

      "must split the business name and address columns equally" in {
        page.select("table thead th").first.hasClass("govuk-!-width-one-half") mustBe true
      }

      "must keep the searched postcode in the input" in {
        page.select("input#value").attr("value") mustBe "G5 8NP"
      }

      "must not render the record count or pagination when there are 10 or fewer results" in {
        page.select("#results-count").size mustBe 0
        page.select(".govuk-pagination").size mustBe 0
      }
    }

    "when showing a page of more than 10 results" - {
      val page = parse(view(form.fill("G1 1AA"), results, PaginationParams(25, 10, 2)))

      "must render the record count above the table" in {
        page.select("#results-count").text mustBe "Displaying 11 to 20 of 25 records"
      }

      "must render pagination links carrying the encoded postcode and page number" in {
        page.select(".govuk-pagination__prev a").attr("href") mustBe
          routes.SearchForRegisteredBusinessController.onPageLoad(Some("G1 1AA"), 1).url
        page.select(".govuk-pagination__next a").attr("href") mustBe
          routes.SearchForRegisteredBusinessController.onPageLoad(Some("G1 1AA"), 3).url
        page.select(".govuk-pagination__item--current a").text mustBe "2"
      }
    }

    "when the form has errors" - {
      val page = parse(view(form.bind(Map("value" -> ""))))

      "must prefix the title with Error:" in {
        page.title must startWith("Error: Search for a Machine Games Duty registered business")
      }

      "must render the error summary linking to the input and the inline error" in {
        page.select(".govuk-error-summary__title").text mustBe "There is a problem"
        page.select(".govuk-error-summary a[href=#value]").text mustBe "Enter postcode"
        page.select(".govuk-error-message").text mustBe "Error: Enter postcode"
      }
    }
  }
}
