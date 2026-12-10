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

package uk.gov.hmrc.gamblingsearchfrontend.views.components

import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import org.scalatestplus.play.guice.GuiceOneAppPerSuite
import play.api.i18n.{Messages, MessagesApi}
import play.api.mvc.Call
import play.api.test.FakeRequest
import uk.gov.hmrc.gamblingsearchfrontend.views.html.components.{BulletList, H1, Pagination, Paragraph, ParagraphMessageWithLink}

class ComponentsSpec extends AnyFreeSpec with Matchers with GuiceOneAppPerSuite {

  implicit val messages: Messages = app.injector.instanceOf[MessagesApi].preferred(FakeRequest())

  "H1" - {
    val h1 = app.injector.instanceOf[H1]

    "must render the message with default classes and no id" in {
      val el = Jsoup.parse(h1("pageNotFound.heading").body).selectFirst("h1")

      el.text mustBe "Page not found"
      el.className mustBe "govuk-heading-l"
      el.hasAttr("id") mustBe false
    }

    "must render a custom class and id" in {
      val el = Jsoup
        .parse(h1("pageNotFound.heading", classes = "govuk-heading-xl", id = Some("heading")).body)
        .selectFirst("h1")

      el.className mustBe "govuk-heading-xl"
      el.id mustBe "heading"
    }
  }

  "Paragraph" - {
    val p = app.injector.instanceOf[Paragraph]

    "must render the message with the govuk-body class" in {
      val el = Jsoup.parse(p("pageNotFound.p1").body).selectFirst("p")

      el.text mustBe "If you typed the web address, check it is correct."
      el.hasClass("govuk-body") mustBe true
      el.hasClass("govuk-!-font-weight-bold") mustBe false
    }

    "must render bold text" in {
      Jsoup
        .parse(p("pageNotFound.p1", bold = true).body)
        .selectFirst("p")
        .hasClass("govuk-!-font-weight-bold") mustBe true
    }
  }

  "BulletList" - {
    val list = app.injector.instanceOf[BulletList]

    "must render each item as a bullet with no id by default" in {
      val ul = Jsoup.parse(list(Seq("pageNotFound.p1", "pageNotFound.p2")).body).selectFirst("ul")

      ul.className mustBe "govuk-list govuk-list--bullet"
      ul.hasAttr("id") mustBe false
      ul.select("li").size mustBe 2
    }

    "must render an id" in {
      Jsoup.parse(list(Seq("pageNotFound.p1"), id = Some("list")).body).selectFirst("ul").id mustBe "list"
    }
  }

  "ParagraphMessageWithLink" - {
    val component = app.injector.instanceOf[ParagraphMessageWithLink]

    "must render just a link using the defaults" in {
      val link = Jsoup.parse(component(linkMessage = "link", linkUrl = "/url").body).selectFirst("p.govuk-body a")

      link.text mustBe "link"
      link.attr("href") mustBe "/url"
      link.className mustBe "govuk-link"
      link.attr("target") mustBe "_self"
      link.hasAttr("rel") mustBe false
      link.hasAttr("id") mustBe false
    }

    "must render surrounding text, rel, id and a full stop" in {
      val doc = Jsoup.parse(
        component(
          message1 = Some("before"),
          linkMessage = "link",
          message2 = Some("after"),
          linkUrl = "/url",
          linkRel = "noreferrer",
          linkFullStop = true,
          linkId = Some("the-link")
        ).body
      )

      doc.selectFirst("p").text mustBe "before link. after"
      doc.selectFirst("a").attr("rel") mustBe "noreferrer"
      doc.selectFirst("a").id mustBe "the-link"
    }

    "must omit the class and target when they are empty" in {
      val link = Jsoup
        .parse(component(linkMessage = "link", linkUrl = "/url", linkClass = "", target = "").body)
        .selectFirst("a")

      link.hasAttr("class") mustBe false
      link.hasAttr("target") mustBe false
    }

    "must render a disabled span instead of a link when maxLimit is reached" in {
      val doc  = Jsoup.parse(component(linkMessage = "link", linkUrl = "/url", maxLimit = true).body)
      val span = doc.selectFirst("span")

      doc.select("a").size mustBe 0
      span.text mustBe "link"
      span.className mustBe "govuk-link govuk-link--disabled"
      span.attr("aria-disabled") mustBe "true"
    }

    "must render a disabled span without a class when linkClass is empty" in {
      val doc = Jsoup.parse(component(linkMessage = "link", linkUrl = "/url", linkClass = "", maxLimit = true).body)

      doc.selectFirst("span").hasAttr("class") mustBe false
    }
  }

  "Pagination" - {
    val pagination = app.injector.instanceOf[Pagination]

    def pageUrl(page: Int): Call = Call("GET", s"/search?page=$page")

    def render(pageNo: Int, totalPages: Int): Document = Jsoup.parse(pagination(pageNo, totalPages, pageUrl).body)

    "must render nothing when there is only one page" in {
      render(1, 1).select("nav").size mustBe 0
    }

    "must render page links with the current page marked and accessible labels" in {
      val doc   = render(2, 3)
      val items = doc.select(".govuk-pagination__item a")

      doc.select("nav.govuk-pagination").attr("aria-label") mustBe "Pagination"
      items.eachText.toArray mustBe Array("1", "2", "3")
      items.eachAttr("href").toArray mustBe Array("/search?page=1", "/search?page=2", "/search?page=3")
      items.get(0).attr("aria-label") mustBe "Page 1"
      doc.select(".govuk-pagination__item--current a").attr("aria-current") mustBe "page"
      doc.select(".govuk-pagination__item--current a").text mustBe "2"
    }

    "must render previous and next links on a middle page" in {
      val doc = render(2, 3)

      doc.select(".govuk-pagination__prev a").attr("href") mustBe "/search?page=1"
      doc.select(".govuk-pagination__prev a").text mustBe "Previous page"
      doc.select(".govuk-pagination__next a").attr("href") mustBe "/search?page=3"
      doc.select(".govuk-pagination__next a").text mustBe "Next page"
    }

    "must omit previous on the first page and next on the last page" in {
      render(1, 3).select(".govuk-pagination__prev").size mustBe 0
      render(3, 3).select(".govuk-pagination__next").size mustBe 0
    }
  }
}
