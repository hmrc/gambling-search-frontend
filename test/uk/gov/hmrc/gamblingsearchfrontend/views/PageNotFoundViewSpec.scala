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
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import org.scalatestplus.play.guice.GuiceOneAppPerSuite
import play.api.i18n.{Messages, MessagesApi}
import play.api.mvc.Request
import play.api.test.FakeRequest
import uk.gov.hmrc.gamblingsearchfrontend.views.html.PageNotFoundView

class PageNotFoundViewSpec extends AnyFreeSpec with Matchers with GuiceOneAppPerSuite {

  implicit val request: Request[?] = FakeRequest()
  implicit val messages: Messages  = app.injector.instanceOf[MessagesApi].preferred(request)

  private val view           = app.injector.instanceOf[PageNotFoundView]
  private val serviceDeskUrl = "https://www.gov.uk/find-hmrc-contacts/technical-support-with-hmrc-online-services"

  "PageNotFoundView" - {

    "must render the page with correct heading and service desk link" in {
      val doc  = Jsoup.parse(view(serviceDeskUrl).body)
      val link = doc.select("#service-desk-link")

      doc.title mustBe "Page not found - The Machine Games Duty register - GOV.UK"
      doc.select("h1").text mustBe "Page not found"
      doc.select("p").text must include("If you typed the web address, check it is correct.")
      doc.select("p").text must include("If you pasted the web address, check you copied the entire address.")
      link.attr("href") mustBe serviceDeskUrl
      link.attr("target") mustBe "_blank"
      link.attr("rel")     must include("noreferrer")
    }
  }
}
